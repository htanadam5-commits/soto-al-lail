package com.getcapacitor.myapp;

import static org.junit.Assert.*;

import android.app.Instrumentation;
import android.content.Intent;
import android.webkit.WebView;
import com.htanadam5.sotoallail.MainActivity;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class ExampleInstrumentedTest {

    @Test
    public void anonymousAuthAndOnlineLobbyWorkInWebView() throws Exception {
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        assertEquals("com.htanadam5.sotoallail",
                instrumentation.getTargetContext().getPackageName());

        Intent intent = new Intent(instrumentation.getTargetContext(), MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        MainActivity activity = (MainActivity) instrumentation.startActivitySync(intent);
        try {
            WebView webView = activity.getBridge().getWebView();
            assertNotNull(webView);

            long pageDeadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(60);
            while (System.nanoTime() < pageDeadline) {
                String ready = evaluate(activity,
                        "document.readyState==='complete' && typeof firebase==='object' "
                                + "&& typeof ensureAnonymousAuth==='function' ? 'ready' : 'waiting'");
                if (ready.contains("ready")) {
                    break;
                }
                Thread.sleep(500);
            }
            assertTrue("Game and Firebase scripts did not load",
                    evaluate(activity, "document.readyState==='complete' "
                            + "&& typeof firebase==='object' "
                            + "&& typeof ensureAnonymousAuth==='function' ? 'ready' : 'waiting'")
                            .contains("ready"));

            evaluate(activity,
                    "window.__apkOnlineTest='pending';"
                            + "(async function(){try{"
                            + "var user=await ensureAnonymousAuth();"
                            + "if(!user||!user.isAnonymous)throw new Error('anonymous-auth-failed');"
                            + "var ref=firebase.database().ref('.info/connected');"
                            + "await new Promise(function(resolve,reject){"
                            + "var timer=setTimeout(function(){ref.off('value',changed);"
                            + "reject(new Error('database-connect-timeout'));},30000);"
                            + "function changed(snapshot){if(snapshot.val()===true){"
                            + "clearTimeout(timer);ref.off('value',changed);resolve();}}"
                            + "function failed(error){clearTimeout(timer);"
                            + "ref.off('value',changed);reject(error);}"
                            + "ref.on('value',changed,failed);});"
                            + "await firebase.database().ref('rooms/srv0/players').once('value');"
                            + "window.__apkOnlineTest='PASS:'+JSON.stringify("
                            + "{anonymous:true,connected:true,lobbyRead:true});"
                            + "}catch(error){window.__apkOnlineTest='FAIL:'"
                            + "+(error.code||error.message||String(error));}})();");

            long onlineDeadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(75);
            String result = "";
            while (System.nanoTime() < onlineDeadline) {
                result = evaluate(activity, "window.__apkOnlineTest||''");
                if (result.contains("PASS:")) {
                    break;
                }
                if (result.contains("FAIL:")) {
                    fail("Firebase online test failed: " + result);
                }
                Thread.sleep(500);
            }
            assertTrue("Timed out waiting for anonymous Firebase login and lobby access: " + result,
                    result.contains("PASS:"));
            assertTrue(result.contains("anonymous"));
            assertTrue(result.contains("connected"));
            assertTrue(result.contains("lobbyRead"));
        } finally {
            instrumentation.runOnMainSync(activity::finish);
        }
    }

    private String evaluate(MainActivity activity, String script) throws Exception {
        AtomicReference<String> result = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() ->
                activity.getBridge().getWebView().evaluateJavascript(script, value -> {
                    result.set(value);
                    latch.countDown();
                }));
        assertTrue("JavaScript evaluation timed out", latch.await(10, TimeUnit.SECONDS));
        return result.get() == null ? "" : result.get();
    }
}
