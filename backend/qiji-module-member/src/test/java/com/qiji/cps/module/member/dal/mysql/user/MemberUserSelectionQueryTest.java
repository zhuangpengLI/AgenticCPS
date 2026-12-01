package com.qiji.cps.module.member.dal.mysql.user;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.qiji.cps.framework.common.pojo.PageParam;
import com.qiji.cps.framework.common.pojo.PageResult;
import com.qiji.cps.framework.common.util.object.BeanUtils;
import com.qiji.cps.module.member.controller.admin.user.vo.MemberUserPageReqVO;
import com.qiji.cps.module.member.dal.dataobject.user.MemberUserDO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MemberUserSelectionQueryTest {

    @BeforeAll
    static void initializeMetadata() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "member-selection"),
                MemberUserDO.class);
    }

    @Test
    void selectionFiltersBindExactIdEnabledStatusAndEmail() {
        long id = 9007199254740993L;
        String email = "member' OR '1'='1@example.com";
        MemberUserPageReqVO request = BeanUtils.toBean(Map.of("id", id, "email", email, "status", 0),
                MemberUserPageReqVO.class);
        AbstractWrapper<?, ?, ?> query = capture(request);

        String sql = query.getSqlSegment();
        assertTrue(sql.contains("email"), "Email filter must reach the query");
        assertTrue(sql.contains("status"), "Enabled-only selection must reach the query");
        assertTrue(sql.contains("id ="), "ID filter must use an exact match");
        assertFalse(sql.contains(email), "User input must remain a bound parameter");
        assertTrue(query.getParamNameValuePairs().containsValue(id));
        assertTrue(query.getParamNameValuePairs().containsValue(0));
        assertTrue(query.getParamNameValuePairs().containsValue("%" + email + "%"));
    }

    @Test
    void absentOptionalFiltersDoNotRestrictThePage() {
        String sql = capture(new MemberUserPageReqVO()).getSqlSegment();
        assertFalse(sql.contains("email"));
        assertFalse(sql.contains("status"));
        assertFalse(sql.contains("id ="));
    }

    private AbstractWrapper<?, ?, ?> capture(MemberUserPageReqVO request) {
        MemberUserMapper mapper = mock(MemberUserMapper.class, CALLS_REAL_METHODS);
        doReturn(new PageResult<>(List.of(), 0L)).when(mapper)
                .selectPage(any(PageParam.class), any(Wrapper.class));
        mapper.selectPage(request);
        ArgumentCaptor<Wrapper<MemberUserDO>> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(mapper).selectPage(any(PageParam.class), captor.capture());
        return (AbstractWrapper<?, ?, ?>) captor.getValue();
    }
}
