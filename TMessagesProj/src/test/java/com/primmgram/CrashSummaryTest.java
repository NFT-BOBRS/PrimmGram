package com.primmgram;

import org.junit.Test;
import static org.junit.Assert.*;

public class CrashSummaryTest {
    @Test public void omitsMessageAndFileNamesEvenInCause() {
        Exception reason=new IllegalStateException("private message");
        reason.setStackTrace(new StackTraceElement[]{new StackTraceElement("com.primmgram.Demo","render","/private/file",27)});
        String trace=CrashSummary.format(new RuntimeException("secret",reason),true,34,74259,10);
        assertFalse(trace.contains("secret"));
        assertFalse(trace.contains("private"));
        assertTrue(trace.contains("Demo.render#27"));
        assertTrue(trace.contains("IllegalStateException"));
    }
    @Test public void cyclicCauseCannotHangTheHandler() {
        Throwable a=new Exception(), b=new Exception(a);
        a.initCause(b);
        assertTrue(CrashSummary.format(a,false,30,10,20).length()<=4096);
    }
}
