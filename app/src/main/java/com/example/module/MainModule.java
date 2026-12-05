package com.example.module;

import android.app.ActivityManager;
import androidx.annotation.NonNull;
import java.lang.reflect.Method;
import java.util.List;
import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.annotations.AfterInvocation;
import io.github.libxposed.api.annotations.BeforeInvocation;
import io.github.libxposed.api.annotations.XposedHooker;

public class MainModule extends XposedModule {

    public MainModule(@NonNull XposedInterface base, @NonNull ModuleLoadedParam param) {
        super(base, param);
    }

    @Override
    public void onPackageLoaded(@NonNull PackageLoadedParam param) {
        super.onPackageLoaded(param);
        if (!"com.tencent.mobileqq".equals(param.getPackageName())) {
            return;
        }

        // 1. 伪造进程重要性为前台 (IMPORTANCE_FOREGROUND = 100)
        try {
            Method getProcessesMethod = ActivityManager.class.getDeclaredMethod("getRunningAppProcesses");
            hook(getProcessesMethod, ProcessHooker.class);
        } catch (Throwable t) {
            log("Hook getRunningAppProcesses failed", t);
        }

        // 2. 拦截 QQ 内部前后台管理器 mqq.app.Foreground 的切后台方法
        try {
            Class<?> foregroundClass = param.getClassLoader().loadClass("mqq.app.Foreground");
            for (Method method : foregroundClass.getDeclaredMethods()) {
                String name = method.getName();
                if ("onPause".equals(name) || "onStop".equals(name)) {
                    hook(method, SkipMethodHooker.class);
                }
            }
        } catch (Throwable t) {
            log("Hook mqq.app.Foreground skipped", t);
        }
    }

    @XposedHooker
    public static class ProcessHooker implements Hooker {
        @AfterInvocation
        public static void after(@NonNull AfterHookCallback callback) {
            @SuppressWarnings("unchecked")
            List<ActivityManager.RunningAppProcessInfo> list =
                    (List<ActivityManager.RunningAppProcessInfo>) callback.getResult();
            if (list != null) {
                for (ActivityManager.RunningAppProcessInfo info : list) {
                    if ("com.tencent.mobileqq".equals(info.processName)) {
                        info.importance = ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND;
                        info.importanceReasonCode = 0;
                    }
                }
            }
        }
    }

    @XposedHooker
    public static class SkipMethodHooker implements Hooker {
        @BeforeInvocation
        public static void before(@NonNull BeforeHookCallback callback) {
            callback.returnAndSkip(null);
        }
    }
}
