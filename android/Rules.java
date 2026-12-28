package io.github.azylah.wechatdraft;

import java.util.Locale;

/** Logic shared by notification intake, the editor and final verification. */
final class Rules {
    static final long TTL = 10 * 60_000L;
    static final String WX = "com.tencent.mm";
    static boolean accepts(String pkg, boolean summary, String name, String body, String names) {
        if (!WX.equals(pkg) || summary || name.isEmpty() || body.isEmpty() ||
            name.equals("微信") || name.equalsIgnoreCase("WeChat") ||
            body.matches("(?s)^\\[\\d+条\\].*") || body.contains("你收到了一条消息") ||
            body.contains("你收到了一条微信消息") || body.equals("发来一条消息")) return false;
        for (String n : names.split("[,，\\n]")) if (name.equals(n.trim())) return true;
        return false;
    }
    static boolean autoEligible(String text) {
        String b = text.toLowerCase(Locale.ROOT);
        return !b.matches("(?s).*([0-9]{4,}|验证码|校验码|动态码|密码|口令|银行卡|转账|verification|passcode|otp|https?://).*");
    }
    static boolean matches(String name, String body, long time, String currentName,
                           String currentBody, long currentTime, long age) {
        return age >= 0 && age < TTL && name.equals(currentName)
            && body.equals(currentBody) && time == currentTime;
    }
    private Rules() {}
}
