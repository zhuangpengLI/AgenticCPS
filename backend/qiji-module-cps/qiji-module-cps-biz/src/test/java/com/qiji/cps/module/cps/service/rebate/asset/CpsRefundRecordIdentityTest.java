package com.qiji.cps.module.cps.service.rebate.asset;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.qiji.cps.module.cps.dal.dataobject.rebate.CpsRebateRecordDO;
import org.junit.jupiter.api.Test;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

/** Isolated schema contract: allocations remain unique while refunds are an append-only journal. */
class CpsRefundRecordIdentityTest {
    @Test
    void explicitNullRefundRoleIsSentToDatabase() throws Exception {
        var field=CpsRebateRecordDO.class.getDeclaredField("splitRole");
        assertEquals(FieldStrategy.ALWAYS,field.getAnnotation(TableField.class).insertStrategy());
        assertNull(CpsRebateRecordDO.builder().rebateType("refund").splitRole(null).build().getSplitRole());
    }
    @Test
    void multipleRefundDeltasCoexistWithoutWeakeningAllocationUniqueness() throws Exception {
        try(var connection=DriverManager.getConnection("jdbc:h2:mem:refund-identity-"+UUID.randomUUID()+";MODE=MySQL","sa","");
            var statement=connection.createStatement()) {
            statement.execute("CREATE TABLE rebate_identity (id bigint primary key, tenant_id bigint not null, order_id bigint not null, rebate_type varchar(32) not null, split_role varchar(32) null default 'SELF', unique(tenant_id,order_id,rebate_type,split_role))");
            statement.executeUpdate("INSERT INTO rebate_identity VALUES(1,1,22,'rebate','SELF')");
            assertThrows(SQLException.class,()->statement.executeUpdate("INSERT INTO rebate_identity VALUES(2,1,22,'rebate','SELF')"));
            statement.executeUpdate("INSERT INTO rebate_identity VALUES(3,1,22,'refund',NULL)");
            statement.executeUpdate("INSERT INTO rebate_identity VALUES(4,1,22,'refund',NULL)");
            statement.executeUpdate("INSERT INTO rebate_identity VALUES(5,1,22,'refund',NULL)");
            statement.executeUpdate("INSERT INTO rebate_identity VALUES(6,2,22,'rebate','SELF')");
            try(var rows=statement.executeQuery("SELECT COUNT(*) FROM rebate_identity WHERE tenant_id=1 AND rebate_type='refund'")) {
                assertTrue(rows.next()); assertEquals(3,rows.getInt(1));
            }
        }
    }
}
