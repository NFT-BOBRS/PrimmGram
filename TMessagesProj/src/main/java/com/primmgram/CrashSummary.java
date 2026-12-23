package com.primmgram;

/** A single short local report. No messages, file paths, thread names or account data. */
public final class CrashSummary {
    private CrashSummary() {}

    public static String format(Throwable failure, boolean main, int sdk, int build, long timestamp) {
        StringBuilder text=new StringBuilder(800);
        text.append("PrimmGram ").append(build).append(" · API ").append(sdk)
                .append(main ? " · UI" : " · worker").append(" · ").append(timestamp);
        for (int n=0; failure!=null && n<3; n++, failure=failure.getCause()) {
            text.append('\n').append(failure.getClass().getName());
            int count=0;
            for (StackTraceElement frame : failure.getStackTrace()) {
                String type=frame.getClassName();
                if (count>1 && !type.startsWith("org.telegram.") && !type.startsWith("com.primmgram.")) continue;
                text.append('\n').append(type).append('.').append(frame.getMethodName()).append('#').append(frame.getLineNumber());
                if (++count>=10 || text.length()>=3000) break;
            }
        }
        return text.substring(0,Math.min(text.length(),4096));
    }
}
