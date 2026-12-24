package com.marwan.shifts;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * The release check. One public call to GitHub, no token, no account, and nothing about the phone in it: the
 * answer is the newest release of the app's own repository, and the only thing kept from it is what the settings
 * card prints.
 */
final class Update {
    private Update() {}

    static final class Info {
        String tag = "", name = "", body = "", apkUrl = "", pageUrl = "";
        long size = 0;
        int assetCount = 0;

        /** The first two lines of the release note, with the markdown taken out, for «إيش الجديد». */
        String summary() {
            if (body == null) return "";
            StringBuilder sb = new StringBuilder();
            int lines = 0;
            for (String raw : body.split("\n")) {
                String line = raw.trim();
                if (line.length() == 0) continue;
                line = line.replaceAll("^#+\\s*", "").replaceAll("^[-*]\\s+", "").replace("**", "").replace("`", "");
                if (line.length() == 0) continue;
                if (sb.length() > 0) sb.append('\n');
                sb.append(line);
                if (++lines >= 2) break;
            }
            return sb.toString();
        }
    }

    static String api() { return "https://api.github.com/repos/" + BuildConfig.UPDATE_REPO + "/releases/latest"; }

    /**
     * Reads the release. Returns null when the answer is not a release we can use, so the caller can say "مفيش نت"
     * or keep what it had instead of showing a broken card.
     */
    static Info parse(String json) {
        if (json == null) return null;
        try {
            JSONObject o = new JSONObject(json);
            Info i = new Info();
            i.tag = o.optString("tag_name", "");
            i.name = o.optString("name", "");
            i.body = o.optString("body", "");
            i.pageUrl = o.optString("html_url", "");
            // no release date is read here: it was parsed into a field nothing ever displayed, and the value was
            // always 0 because GitHub sends the date as text, not as a number
            if (i.tag.length() == 0) return null;
            JSONArray assets = o.optJSONArray("assets");
            String firstApk = "";
            if (assets != null) {
                i.assetCount = assets.length();
                String version = Version.plain(i.tag);
                for (int a = 0; a < assets.length(); a++) {
                    JSONObject as = assets.optJSONObject(a);
                    if (as == null) continue;
                    String nm = as.optString("name", "");
                    if (!nm.toLowerCase().endsWith(".apk")) continue;
                    String url = as.optString("browser_download_url", "");
                    if (url.length() == 0) continue;
                    if (firstApk.length() == 0) firstApk = url;
                    // the asset that carries the version number is the one for this release, not the permanent name
                    if (version.length() > 0 && nm.contains(version)) {
                        i.apkUrl = url;
                        i.size = as.optLong("size", 0);
                        break;
                    }
                }
                if (i.apkUrl.length() == 0) { i.apkUrl = firstApk; i.size = 0; }
            }
            if (i.pageUrl.length() == 0 && i.tag.length() > 0)
                i.pageUrl = "https://github.com/" + BuildConfig.UPDATE_REPO + "/releases/tag/" + i.tag;
            return i;
        } catch (Throwable t) {
            return null;
        }
    }

    /** True when the release is worth telling him about. */
    static boolean isNewer(Info i, String current) { return i != null && Version.newer(i.tag, current); }

    /**
     * Whether this build takes its updates from the repository's releases. The fresh build does not: it carries its
     * own package id so it can sit beside the real app, and the file on the release is the real app. Offering it
     * would end in the install guard refusing the file as another package, which reads as a bug rather than a
     * decision. One rule, read by the check and by the card.
     */
    static boolean selfUpdates() { return !BuildConfig.FRESH; }
}
