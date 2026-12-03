package io.github.lwarqiu1shz.arqiucore.core;

import java.util.ArrayList;
import java.util.List;

/**
 * 版本号比较。只看数字部分："1.1.4+26.1.2NeoForge-r3" 与 "1.1.4" 相同。
 * 数字相同时，带 -beta / -alpha 之类后缀的算更旧（但本机测试用的 -rN 不算后缀）。
 */
public final class Versions {
    private Versions() {
    }

    /** a 比 b 新返回正数，相同返回 0，更旧返回负数。 */
    public static int compare(String a, String b) {
        Parsed pa = parse(a);
        Parsed pb = parse(b);
        int n = Math.max(pa.numbers.size(), pb.numbers.size());
        for (int i = 0; i < n; i++) {
            long x = i < pa.numbers.size() ? pa.numbers.get(i) : 0;
            long y = i < pb.numbers.size() ? pb.numbers.get(i) : 0;
            if (x != y) {
                return Long.compare(x, y);
            }
        }
        if (pa.preRelease != pb.preRelease) {
            return pa.preRelease ? -1 : 1;
        }
        return 0;
    }

    /** 去掉 "+" 后面的构建信息和末尾的 -rN，例如 "1.1.4+26.1.2NeoForge-r3" → "1.1.4"。 */
    public static String clean(String version) {
        String v = version == null ? "" : version.trim();
        int plus = v.indexOf('+');
        if (plus >= 0) {
            v = v.substring(0, plus);
        }
        return v.replaceAll("-r\\d+$", "");
    }

    private record Parsed(List<Long> numbers, boolean preRelease) {
    }

    private static Parsed parse(String version) {
        String v = clean(version);
        int dash = v.indexOf('-');
        boolean pre = dash >= 0;
        String main = pre ? v.substring(0, dash) : v;
        List<Long> numbers = new ArrayList<>();
        for (String part : main.split("\\.")) {
            String digits = part.replaceAll("\\D.*$", "");
            try {
                numbers.add(digits.isEmpty() ? 0L : Long.parseLong(digits));
            } catch (NumberFormatException e) {
                numbers.add(0L);
            }
        }
        return new Parsed(numbers, pre);
    }
}
