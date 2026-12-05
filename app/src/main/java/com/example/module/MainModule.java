package com.example.module;

import android.app.ActivityManager;
import androidx.annotation.NonNull;
import java.lang.reflect.Method;
import java.util.List;
import io.github.libxposed.api.XposedModule;

public class MainModule extends XposedModule {

    public MainModule() {
        super();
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
            hook(getProcessesMethod).intercept(chain -> {
                Object result = chain.proceed();
                if (result instanceof List) {
                    @SuppressWarnings("unchecked")
                    List<ActivityManager.RunningAppProcessInfo> list =
                            (List<ActivityManager.RunningAppProcessInfo>) result;
                    for (ActivityManager.RunningAppProcessInfo info : list) {
                        if ("com.tencent.mobileqq".equals(info.processName)) {
                            info.importance = ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND;
                            info.importanceReasonCode = 0;
                        }
                    }
                }
                return result;
            });
        } catch (Throwable t) {
            log("Hook getRunningAppProcesses failed", t);
        }

        // 2. 拦截 QQ 内部前后台管理器 mqq.app.Foreground 的切后台方法
        try {
            Class<?> foregroundClass = param.getDefaultClassLoader().loadClass("mqq.app.Foreground");
            for (Method method : foregroundClass.getDeclaredMethods()) {
                String name = method.getName();
                if ("onPause".equals(name) || "onStop".equals(name)) {
                    hook(method).intercept(chain -> null);
                }
            }
        } catch (Throwable t) {
            log("Hook mqq.app.Foreground skipped", t);
        }
    }
}
