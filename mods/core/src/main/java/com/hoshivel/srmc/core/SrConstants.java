package com.hoshivel.srmc.core;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Shared immutable constants and strict external URL allowlist for sr-mc v1.0.0.
 */
public final class SrConstants {
    public static final String MOD_ID = "sr_mc";
    public static final String MOD_NAME = "Shattered Realms: Astral Sandbox";
    public static final String VERSION = "1.0.0";
    public static final int CANVAS_WIDTH = 480;
    public static final int CANVAS_HEIGHT = 270;
    public static final int GRID_SIZE = 8;
    public static final int MAX_STATE_LENGTH = 4096;

    public static final String URL_DEMO = "https://demo.sr.hoshivel.com/?utm_source=minecraft&utm_medium=mod&utm_campaign=sr_mc_v1";
    public static final String URL_SITE = "https://sr.hoshivel.com/?utm_source=minecraft&utm_medium=mod&utm_campaign=sr_mc_v1";
    public static final String URL_REPO = "https://github.com/Hoshivel/sr-mc";
    public static final String URL_ISSUES = "https://github.com/Hoshivel/sr-mc/issues";
    public static final String URL_ECOSYSTEM = "https://hoshivel.com/?utm_source=minecraft&utm_medium=mod&utm_campaign=sr_mc_v1";
    public static final String URL_SR_DEMO_REPO = "https://github.com/Hoshivel/sr-demo";
    public static final String URL_SR_MINI = "https://github.com/Hoshivel/sr-mini";
    public static final String URL_SR_WALLPAPER = "https://github.com/Hoshivel/sr-wallpaper";
    public static final String URL_SR_DST = "https://github.com/Hoshivel/sr-dst";
    public static final String URL_SR_BALATRO = "https://github.com/Hoshivel/sr-balatro";
    public static final String URL_SR_MINDUSTRY = "https://github.com/Hoshivel/sr-mindustry";
    public static final String URL_SR_TERRARIA = "https://github.com/Hoshivel/sr-terraria";
    public static final String URL_SR_STARDEW = "https://github.com/Hoshivel/sr-stardew";
    public static final String URL_SR_STS = "https://github.com/Hoshivel/sr-sts";

    public static final Set<String> ALLOWED_URLS = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
            URL_DEMO, URL_SITE, URL_REPO, URL_ISSUES, URL_ECOSYSTEM,
            URL_SR_DEMO_REPO, URL_SR_MINI, URL_SR_WALLPAPER,
            URL_SR_DST, URL_SR_BALATRO, URL_SR_MINDUSTRY,
            URL_SR_TERRARIA, URL_SR_STARDEW, URL_SR_STS
    )));

    public static boolean isAllowedUrl(String url) {
        return url != null && ALLOWED_URLS.contains(url);
    }

    private SrConstants() {
    }
}
