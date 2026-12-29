package com.example.bilibilinomedia;

import android.media.session.MediaSession;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class HookEntry implements IXposedHookLoadPackage {

    private static final String TARGET_PKG = "tv.danmaku.bili";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        // 精准作用域：只针对 B 站进程生效，绝不污染其他应用或系统框架
        if (!TARGET_PKG.equals(lpparam.packageName)) {
            return;
        }

        try {
            // 1. 拦截系统原生 MediaSession.setActive(true)
            XposedHelpers.findAndHookMethod(
                MediaSession.class,
                "setActive",
                boolean.class,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        // 强制永远处于非活跃态，系统媒体中心和流体云就抓不到它
                        param.args[0] = false;
                    }
                }
            );

            // 2. 拦截 MediaSession.setPlaybackState(...) 防止强刷状态栏卡片
            XposedHelpers.findAndHookMethod(
                MediaSession.class,
                "setPlaybackState",
                "android.media.session.PlaybackState",
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        param.setResult(null);
                    }
                }
            );

            // 3. 拦截 MediaSession.setMetadata(...) 防止把视频封面/标题推给灵动岛
            XposedHelpers.findAndHookMethod(
                MediaSession.class,
                "setMetadata",
                "android.media.MediaMetadata",
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        param.setResult(null);
                    }
                }
            );

            XposedBridge.log("[BiliNoMedia] 已成功拦截 B 站 MediaSession 注册");
        } catch (Throwable t) {
            XposedBridge.log("[BiliNoMedia] Hook 失败: " + t.getMessage());
        }
    }
}
