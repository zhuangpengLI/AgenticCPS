package com.qiji.cps.module.ai.service.write;

import com.qiji.cps.framework.common.pojo.CommonResult;
import com.qiji.cps.framework.common.pojo.PageResult;
import com.qiji.cps.module.ai.controller.admin.write.vo.AiWriteGenerateReqVO;
import com.qiji.cps.module.ai.controller.admin.write.vo.AiWriteGenerateRespVO;
import com.qiji.cps.module.ai.controller.admin.write.vo.AiWritePageReqVO;
import com.qiji.cps.module.ai.dal.dataobject.write.AiWriteDO;
import reactor.core.publisher.Flux;

/**
 * AI 写作 Service 接口
 *
 * @author xiaoxin
 */
public interface AiWriteService {

    /**
     * 生成写作内容
     *
     * @param generateReqVO 作文生成请求参数
     * @param userId        用户编号
     * @return 生成结果：每帧为本次内容片段，以及截至当前的用量
     */
    Flux<CommonResult<AiWriteGenerateRespVO>> generateWriteContent(AiWriteGenerateReqVO generateReqVO, Long userId);

    /**
     * 删除写作
     *
     * @param id 编号
     */
    void deleteWrite(Long id);

    /**
     * 获得写作
     *
     * @param id 编号
     * @return AI 写作
     */
    AiWriteDO getWrite(Long id);

    /**
     * 获得写作分页
     *
     * @param pageReqVO 分页查询
     * @return AI 写作分页
     */
    PageResult<AiWriteDO> getWritePage(AiWritePageReqVO pageReqVO);

}
