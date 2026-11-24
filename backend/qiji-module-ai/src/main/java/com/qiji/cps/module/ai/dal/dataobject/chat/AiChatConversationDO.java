package com.qiji.cps.module.ai.dal.dataobject.chat;

import com.qiji.cps.framework.mybatis.core.dataobject.BaseDO;
import com.qiji.cps.module.ai.dal.dataobject.model.AiChatRoleDO;
import com.qiji.cps.module.ai.dal.dataobject.model.AiModelDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.*;

import java.time.LocalDateTime;

/**
 * AI Chat 对话 DO
 *
 * 用户每次发起 Chat 聊天时，会创建一个 {@link AiChatConversationDO} 对象，将它的消息关联在一起
 *
 * @author fansili
 * @since 2024/4/14 17:35
 */
@TableName("ai_chat_conversation")
@KeySequence("ai_chat_conversation_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiChatConversationDO extends BaseDO {

    private Long sourceConversationId;

    public static final String TITLE_DEFAULT = "新对话";

    /**
     * ID 编号，自增
     */
    @TableId
    private Long id;

    /**
     * 用户编号
     *
     * 关联 AdminUserDO 的 userId 字段
     */
    private Long userId;

    /**
     * 对话所有者用户类型（ADMIN/MEMBER）
     */
    private String ownerUserType;
    /**
     * 会员编号，仅会员对话使用
     */
    private Long memberId;
    /**
     * 对话模式（STANDARD/SELF_MCP_TEST）
     */
    private String chatMode;
    /**
     * MCP Client 名称
     */
    private String mcpClientName;
    /** 创建会话时选择的系统预设编码 */
    private String rolePresetCode;
    /** 创建会话时固定的角色版本 */
    private Integer roleVersion;
    /** 创建会话时固定的能力快照（JSON） */
    private String effectiveCapabilitySnapshot;
    /** 创建会话时固定的 Skill 快照（JSON） */
    private String skillSnapshot;
    /** 会话创建时授权的文件型技能包编号快照。 */
    private String packageSkillSnapshot;
    /** 创建会话时固定的 MCP 策略快照（JSON） */
    private String mcpPolicySnapshot;
    /**
     * 是否允许执行变更类工具
     */
    private Boolean allowMutation;
    /**
     * 身份绑定时间
     */
    private LocalDateTime identityBoundTime;

    /**
     * 对话标题
     *
     * 默认由系统自动生成，可用户手动修改
     */
    private String title;
    /**
     * 是否置顶
     */
    private Boolean pinned;
    /**
     * 置顶时间
     */
    private LocalDateTime pinnedTime;

    /**
     * 角色编号
     *
     * 关联 {@link AiChatRoleDO#getId()}
     */
    private Long roleId;

    /**
     * 模型编号
     *
     * 关联 {@link AiModelDO#getId()} 字段
     */
    private Long modelId;
    /**
     * 模型标志
     *
     * 冗余 {@link AiModelDO#getModel()} 字段
     */
    private String model;

    // ========== 对话配置 ==========

    /**
     * 角色设定
     */
    private String systemMessage;
    /**
     * 温度参数
     *
     * 用于调整生成回复的随机性和多样性程度：较低的温度值会使输出更收敛于高频词汇，较高的则增加多样性
     */
    private Double temperature;
    /**
     * 单条回复的最大 Token 数量
     */
    private Integer maxTokens;
    /**
     * 上下文的最大 Message 数量
     */
    private Integer maxContexts;

}
