package com.qiji.cps.module.cps.client;

import java.util.function.Supplier;

/**
 * 当前线程的 CPS 供应商路由执行模式上下文。
 *
 * <p>strict=true 表示严格指定模式（例如管理端手动选择供应商）：只允许调用目标供应商，
 * 不允许静默回退到其他供应商；strict=false 表示自动路由模式。</p>
 */
public final class CpsVendorRouteContext {

    private static final ThreadLocal<Boolean> STRICT_MODE = new ThreadLocal<>();

    private CpsVendorRouteContext() {
    }

    public static boolean isStrict() {
        return Boolean.TRUE.equals(STRICT_MODE.get());
    }

    public static <T> T runStrict(boolean strict, Supplier<T> supplier) {
        Boolean previous = STRICT_MODE.get();
        if (strict) {
            STRICT_MODE.set(Boolean.TRUE);
        } else {
            STRICT_MODE.set(Boolean.FALSE);
        }
        try {
            return supplier.get();
        } finally {
            if (previous != null) {
                STRICT_MODE.set(previous);
            } else {
                STRICT_MODE.remove();
            }
        }
    }

}
