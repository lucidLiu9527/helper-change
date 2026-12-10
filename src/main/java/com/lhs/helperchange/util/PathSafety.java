package com.lhs.helperchange.util;

import com.lhs.helperchange.common.result.ResultCodeEnum;
import com.lhs.helperchange.exception.BusinessException;

import java.nio.file.Path;

/** 统一的路径安全解析：resolve 的结果必须落在目标目录内部，防止路径穿越。 */
public final class PathSafety {

    private PathSafety() {
    }

    public static Path safeResolve(Path baseDir, String relative) {
        if (relative == null) {
            relative = "";
        }
        Path base = baseDir.toAbsolutePath().normalize();
        Path resolved = base.resolve(relative).normalize();
        if (!resolved.startsWith(base)) {
            throw new BusinessException(ResultCodeEnum.PARAM_ERROR.getCode(), "非法文件路径");
        }
        return resolved;
    }
}
