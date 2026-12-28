#!/usr/bin/env bash
# Run with Android SDK platform 35, JDK 17+ and org.json:json on the classpath.
set -eu
cd "$(dirname "$0")"
classes=$(mktemp -d)
trap 'rm -rf "$classes"' EXIT
cat > "$classes/Checks.java" <<'JAVA'
package io.github.azylah.wechatdraft;
import org.json.JSONObject;
public class Checks {
    static int n;
    static void check(boolean ok) { if(!ok) throw new AssertionError("case "+(n+1)); n++; }
    public static void main(String[] args) throws Exception {
        String names="小李\n阿文， 小王";
        check(Rules.accepts(Rules.WX,false,"阿文","明天见",names));
        check(Rules.accepts(Rules.WX,false,"小王","见面吗",names));
        check(!Rules.accepts(Rules.WX,true,"小李","见面吗",names));
        check(!Rules.accepts("other.app",false,"小李","见面吗",names));
        check(!Rules.accepts(Rules.WX,false,"小李","你收到了一条消息",names));
        check(!Rules.accepts(Rules.WX,false,"小李","[2条] 新消息",names));
        check(!Rules.accepts(Rules.WX,false,"小","明天见",names));
        check(!Rules.accepts(Rules.WX,false,"小李","明天见",""));
        check(!Rules.autoEligible("你的验证码是 123"));
        check(!Rules.autoEligible("OK\n546172"));
        check(!Rules.autoEligible("https://example.com"));
        check(Rules.autoEligible("明天 9 点见？"));
        check(Rules.matches("甲","好",1,"甲","好",1,500));
        check(!Rules.matches("乙","好",1,"甲","好",1,500));
        check(!Rules.matches("甲","好",1,"甲","改天",1,500));
        check(!Rules.matches("甲","好",1,"甲","好",2,500));
        check(!Rules.matches("甲","好",1,"甲","好",1,600000));
        check(Writer.parse(true,new JSONObject("{output:[{type:'reasoning'},{type:'message',content:[{type:'output_text',text:'收到'}]}]}")).equals("收到"));
        check(Writer.parse(false,new JSONObject("{choices:[{message:{content:' 好呀 '}}]}")).equals("好呀"));
        check(Writer.parse(true,new JSONObject("{output:[]}")).isEmpty());
        System.out.println(n+" checks passed");
    }
}
JAVA
cp="$JSON_JAR:$ANDROID_JAR"
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -cp "$cp" -d "$classes" Rules.java Vault.java Writer.java "$classes/Checks.java"
java -cp "$classes:$cp" io.github.azylah.wechatdraft.Checks
