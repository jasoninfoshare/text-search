package com.example.search.domain.es;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.example.search.es.annotation.Esconf;
import com.example.search.domain.OaCollaborativeOffice;
import lombok.Data;

import java.util.Date;

/**
 * 协同办公对es的存储对象（全文检索白名单试点，索引 oa_collaborative_office）
 *
 * 注意：ES 客户端 Jackson 使用 SNAKE_CASE 命名策略，而全文检索共用的排序/聚合字段
 * （publishTime 排序、publishDeptName 部门聚合等）都是 camelCase，
 * 所以 camelCase 字段必须用 @JsonProperty 固定原名，保证与检索查询字段一致。
 * 字段上不要加静态常量：ElasticServiceImpl 用 getDeclaredFields 反射建映射，静态字段也会被当成索引字段。
 */
@Data
public class OaCollaborativeOfficeEs {

    /** 主键id（keyword 存储：跨索引按 id 排序时 text 类型会直接报错） */
    @Esconf(stringType = "keyword")
    private String id;

    /** 标题 */
    private String title;

    /** 正文内容（去 HTML 标签后的纯文本） */
    private String content;

    /** 检索汇聚字段（标题+正文），供 AI 扩词模式 searchText 通道召回 */
    @JsonProperty("searchText")
    private String searchText;

    /** 发布部门名称 */
    @JsonProperty("publishDeptName")
    private String publishDeptName;

    /**
     * 发布时间（填写时间，空则取创建时间）
     * 不加 @JsonFormat：按 epoch 毫秒数值写入，跨索引排序/范围查询时与 date/long 类型兼容
     */
    @JsonProperty("publishTime")
    private Date publishTime;

    /** 用户名 */
    @JsonProperty("userName")
    private String userName;

    /** 用户id */
    @JsonProperty("userId")
    private Long userId;

    /** 部门id */
    @JsonProperty("deptId")
    private Long deptId;

    /** 状态 0-暂存 1-发布 2-撤下 */
    private String status;

    /** 业务类型，固定 xtbg（协同办公），检索时 term 过滤防脏数据 */
    @Esconf(stringType = "keyword")
    @JsonProperty("bizType")
    private String bizType;

    /**
     * 由协同办公主表实体转换：正文去 HTML 标签并压缩空白
     */
    public static OaCollaborativeOfficeEs from(OaCollaborativeOffice office) {
        OaCollaborativeOfficeEs es = new OaCollaborativeOfficeEs();
        es.setId(office.getId() == null ? null : String.valueOf(office.getId()));
        es.setTitle(office.getTitle());
        String plain = plainText(office.getContent());
        es.setContent(plain);
        es.setSearchText(((office.getTitle() == null) ? "" : office.getTitle()) + " " + (plain == null ? "" : plain));
        es.setPublishDeptName(office.getDeptName());
        es.setPublishTime(office.getCompleteTime() != null ? office.getCompleteTime() : office.getCreateTime());
        es.setUserName(office.getUserName());
        es.setUserId(office.getUserId());
        es.setDeptId(office.getDeptId());
        es.setStatus(office.getStatus());
        es.setBizType("xtbg");
        return es;
    }

    /** 去 HTML 标签并压缩空白 */
    private static String plainText(String html) {
        if (html == null) {
            return null;
        }
        String text = html.replaceAll("<[^>]+>", " ");
        text = text.replace("&nbsp;", " ");
        return text.replaceAll("\\s+", " ").trim();
    }
}
