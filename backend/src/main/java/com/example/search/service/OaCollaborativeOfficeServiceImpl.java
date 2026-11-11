package com.example.search.service;

/**
 * 协同办公（业务单据）全文检索同步钩子 —— 节选
 *
 * 业务单据在 新增 / 修改 / 删除 / 撤下 之后同步维护 ES 索引，设计要点：
 * <ul>
 *   <li>在<b>事务提交后</b>才执行 ES 操作（afterCommit），避免业务回滚导致索引脏数据</li>
 *   <li>所有 ES 异常只记日志，绝不影响主业务</li>
 *   <li>索引未首灌时跳过同步，由重建接口首灌兜底，避免 index_not_found 刷错误日志</li>
 *   <li>写入采用"先删后插"保证幂等；主表无正文列时，由内容助手下载附件抽取正文补齐
 *       （失败则降级为标题级索引）</li>
 * </ul>
 *
 * 说明：本文件为功能节选，仅保留 ES 同步相关代码，业务逻辑与依赖类（业务实体/Mapper/工作流等）已省略，
 * 不可直接编译。完整检索链路见 controller/ElasticDetailController 与 es/service/impl/ElasticServiceImpl。
 *
 * 调用点（业务方法内，逻辑省略）：
 * <pre>
 *   save():    保存后 → syncCollaborativeEsAfterCommit(() -&gt; {
 *                  if (旧记录被物理删除并换新 id) deleteCollaborativeFromEs(旧 id);
 *                  if (发布状态) indexCollaborativeToEs(office);
 *              });
 *   update():  发布状态修改后 → syncCollaborativeEsAfterCommit(() -&gt; indexCollaborativeToEs(office));
 *   delete():  删除后 → syncCollaborativeEsAfterCommit(() -&gt; deleteCollaborativeFromEs(id));
 *   撤下():    撤下后 → syncCollaborativeEsAfterCommit(() -&gt; deleteCollaborativeFromEs(id));
 * </pre>
 */
public class OaCollaborativeOfficeServiceImpl {

    /** 协同办公全文检索索引名 */
    private static final String COLLAB_ES_INDEX = "oa_collaborative_office";

    // @Autowired
    // private ElasticService elasticService;
    //
    // /** 协同办公纳入全文检索开关 */
    // @Value("${es.collaborative.enabled:false}")
    // private boolean collabEsEnabled;

    /**
     * 事务提交后执行 ES 同步；无事务时直接执行。ES 异常只记日志，绝不影响主业务
     */
    private void syncCollaborativeEsAfterCommit(Runnable runnable) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    runCollaborativeEsQuietly(runnable);
                }
            });
        } else {
            runCollaborativeEsQuietly(runnable);
        }
    }

    private void runCollaborativeEsQuietly(Runnable runnable) {
        try {
            runnable.run();
        } catch (Exception e) {
            log.error("协同办公同步ES失败", e);
        }
    }

    /** 发布状态的协同单写入/更新 ES 索引（先删后插，幂等）；ES 异常只记日志 */
    private void indexCollaborativeToEs(OaCollaborativeOffice office) {
        if (!collabEsEnabled) {
            return;
        }
        if (office == null || office.getId() == null) {
            return;
        }
        try {
            // 索引未建（未首灌）时跳过，由重建接口首灌兜底，避免 index_not_found 刷错误日志
            if (!elasticService.isExists(COLLAB_ES_INDEX)) {
                log.info("协同办公索引 {} 未创建，跳过同步（待首灌）", COLLAB_ES_INDEX);
                return;
            }
            OaCollaborativeOfficeEs esDoc = OaCollaborativeOfficeEs.from(office);
            // 主表 content 列为空，正文在附件系统的 docx 正文文件里，下载抽取补齐（失败保留标题级索引）
            collaborativeEsContentHelper.fillContent(office, esDoc);
            elasticService.deleteDocById(COLLAB_ES_INDEX, esDoc.getId());
            elasticService.insertDoc(COLLAB_ES_INDEX, esDoc.getId(), esDoc);
        } catch (Exception e) {
            log.error("协同办公写入ES索引失败,id={}", office.getId(), e);
        }
    }

    /** 从 ES 索引删除协同单；ES 异常只记日志 */
    private void deleteCollaborativeFromEs(String id) {
        if (StringUtils.isEmpty(id)) {
            return;
        }
        try {
            // 索引未建（未首灌）时跳过，避免 index_not_found 刷错误日志
            if (!elasticService.isExists(COLLAB_ES_INDEX)) {
                return;
            }
            elasticService.deleteDocById(COLLAB_ES_INDEX, id);
        } catch (Exception e) {
            log.error("协同办公删除ES索引失败,id={}", id, e);
        }
    }
}
