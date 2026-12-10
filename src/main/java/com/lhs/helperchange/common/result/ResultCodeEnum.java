package com.lhs.helperchange.common.result;

import lombok.Getter;

@Getter
public enum ResultCodeEnum {

    SUCCESS(200, "成功"),
    FAIL(201, "失败"),
    SERVICE_ERROR(500, "服务异常"),
    DATA_ERROR(204, "数据异常"),
    ILLEGAL_REQUEST(205, "非法请求"),
    PARAM_ERROR(210, "参数校验异常"),

    CATEGORY_NOT_FOUND(301, "分类不存在"),
    CATEGORY_CODE_EXISTS(302, "分类编码已存在"),
    DOCUMENT_NOT_FOUND(303, "文档不存在"),
    DOCUMENT_SLUG_EXISTS(304, "该分类下已存在相同标识的文档"),
    ASSET_NOT_FOUND(305, "资源不存在"),
    UPLOAD_FAILED(306, "文件上传失败"),
    HOMEPAGE_FILE_NOT_FOUND(307, "首屏模板文件不存在"),
    HOMEPAGE_DOC_NOT_FOUND(308, "首屏文档不存在"),
    HOMEPAGE_FILE_PATH_EXISTS(309, "首屏模板文件路径已存在"),
    HOMEPAGE_DOC_SLUG_EXISTS(310, "首屏文档标识已存在"),
    FILE_TYPE_NOT_ALLOWED(311, "不支持的文件类型"),
    COMMENT_NOT_FOUND(312, "批注不存在"),
    SNAPSHOT_NOT_FOUND(313, "快照不存在"),
    UNAUTHORIZED(401, "未授权"),
    ;

    private final Integer code;
    private final String message;

    ResultCodeEnum(Integer code, String message) {
        this.code = code;
        this.message = message;
    }
}
