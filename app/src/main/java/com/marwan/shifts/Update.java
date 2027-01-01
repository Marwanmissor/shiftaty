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

    /**
     * The list of releases, not `/releases/latest`. That endpoint answers with the newest release that is not marked
     * as a pre-release, so a beta published as a pre-release was invisible to the check: on 25 December build 83 was
     * told it was on the latest version while build 84 sat on the repo, and every future beta would have done the
     * same. The list carries the pre-releases too, and {@link #parse} takes the highest version from it.
     */
    static String api() { return "https://api.github.com/repos/" + BuildConfig.UPDATE_REPO + "/releases?per_page=30"; }

    /**
     * Reads the release. Returns null when the answer is not a release we can use, so the caller can say "مفيش نت"
     * or keep what it had instead of showing a broken card.
     */
    static Info parse(String json) {
        if (json == null) return null;
        // the check asks for the list; a single release is still read, because the card's own tests and any older
        // answer are one object and there is no reason to make them fail
        if (json.trim().startsWith("[")) return parseList(json);
        try {
            JSONObject o = new JSONObject(json);
            return from(o);
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * The newest release in the list, by the same rule the card uses to decide whether it is newer than the running
     * build. Drafts are skipped: a draft is not published and its asset is not downloadable by anyone but him.
     */
    static Info parseList(String json) {
        if (json == null) return null;
        try {
            JSONArray all = new JSONArray(json);
            Info best = null;
            for (int k = 0; k < all.length(); k++) {
                JSONObject o = all.optJSONObject(k);
                if (o == null || o.optBoolean("draft", false)) continue;
                Info i = from(o);
                if (i == null) continue;
                if (best == null || Version.newer(i.tag, best.tag)) best = i;
            }
            return best;
        } catch (Throwable t) {
            return null;
        }
    }

    /** One release object, read into the card's fields. Null when it carries no tag to compare. */
    static Info from(JSONObject o) {
        if (o == null) return null;
        try {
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
            long firstApkSize = 0;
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
                    // the other editions are not this app's update: they carry the same version in their name, and
                    // alphabetical order put «fresh» first, which the install guard then refused (Gemini on 03c92bb)
                    String lower = nm.toLowerCase(java.util.Locale.US);
                    if (lower.contains("fresh") || lower.contains("trial")) continue;
                    // the fallback is a file of this edition too, so it is only remembered after the skip
                    if (firstApk.length() == 0) { firstApk = url; firstApkSize = as.optLong("size", 0); }
                    // the asset that carries the version number is the one for this release, not the permanent name
                    if (version.length() > 0 && nm.contains(version)) {
                        i.apkUrl = url;
                        i.size = as.optLong("size", 0);
                        break;
                    }
                }
                // the fallback's size comes with it: a file of unknown size made the sheet count megabytes instead
                // of a percentage, on the one release where the asset name did not carry the version
                if (i.apkUrl.length() == 0) { i.apkUrl = firstApk; i.size = firstApkSize; }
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
    static boolean selfUpdates() { return selfUpdates(BuildConfig.APPLICATION_ID, BuildConfig.FRESH); }

    /**
     * The rule as a value, so all three editions can be read without building three APKs.
     *
     * Only the package the releases carry updates itself. The fresh build is another package by design, and the trial
     * edition is a third: it read as an updater because it is not the fresh one, looked for a file of its own, skipped
     * the trial and fresh assets, downloaded the real app's APK, and the install guard refused it as another package -
     * a download a day that could never install.
     */
    static boolean selfUpdates(String appId, boolean fresh) {
        return !fresh && appId != null && !appId.endsWith(".trial");
    }
}
