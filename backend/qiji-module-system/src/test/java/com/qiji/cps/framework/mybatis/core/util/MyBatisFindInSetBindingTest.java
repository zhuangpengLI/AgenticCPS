package com.qiji.cps.framework.mybatis.core.util;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.scripting.xmltags.XMLLanguageDriver;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.scripting.defaults.DefaultParameterHandler;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.SqlCommandType;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class MyBatisFindInSetBindingTest {

    @ParameterizedTest
    @EnumSource(value = DbType.class, names = {
            "MYSQL", "ORACLE", "POSTGRE_SQL", "DM", "KINGBASE_ES", "OCEAN_BASE"
    })
    void tenantWebsiteQueryBindsValuesOutsideSqlLiterals(DbType dbType) throws Exception {
        String website = "ops' OR 1=1 --.example";
        QueryWrapper<Object> wrapper = new QueryWrapper<>().apply(
                MyBatisUtils.findInSet(dbType, "websites", 0), website);
        BoundSql boundSql = bind(wrapper);

        try (Connection connection = database();
             PreparedStatement statement = connection.prepareStatement(boundSql.getSql())) {
            assertEquals(1, statement.getParameterMetaData().getParameterCount());
            new DefaultParameterHandler(mappedStatement(), boundSql.getParameterObject(), boundSql)
                    .setParameters(statement);
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next());
                assertEquals("target", result.getString(1));
                assertFalse(result.next());
            }
        }
    }

    @ParameterizedTest
    @EnumSource(value = DbType.class, names = {
            "MYSQL", "ORACLE", "POSTGRE_SQL", "DM", "KINGBASE_ES", "OCEAN_BASE"
    })
    void multipleWebsiteCandidatesBindTheirOwnParameters(DbType dbType) throws Exception {
        List<String> websites = List.of("missing.example", "ops' OR 1=1 --.example");
        QueryWrapper<Object> wrapper = new QueryWrapper<>().apply(
                MyBatisUtils.findInSet(dbType, "websites", websites), websites.toArray());
        BoundSql boundSql = bind(wrapper);

        try (Connection connection = database();
             PreparedStatement statement = connection.prepareStatement(boundSql.getSql())) {
            assertEquals(2, statement.getParameterMetaData().getParameterCount());
            new DefaultParameterHandler(mappedStatement(), boundSql.getParameterObject(), boundSql)
                    .setParameters(statement);
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next());
                assertEquals("target", result.getString(1));
                assertFalse(result.next());
            }
        }
    }

    private static BoundSql bind(QueryWrapper<Object> wrapper) {
        return new XMLLanguageDriver().createSqlSource(new Configuration(),
                "<script>SELECT name FROM system_tenant ${ew.customSqlSegment}</script>", Map.class)
                .getBoundSql(Map.of("ew", wrapper));
    }

    private static MappedStatement mappedStatement() {
        return new MappedStatement.Builder(new Configuration(), "tenantWebsites",
                parameterObject -> null, SqlCommandType.SELECT).build();
    }

    private static Connection database() throws Exception {
        Connection connection = DriverManager.getConnection("jdbc:h2:mem:");
        try (var statement = connection.createStatement()) {
            statement.execute("CREATE ALIAS FIND_IN_SET FOR '"
                    + MyBatisFindInSetBindingTest.class.getName() + ".findInSet'");
            statement.execute("CREATE TABLE system_tenant (name VARCHAR(50), websites VARCHAR(255))");
            statement.execute("INSERT INTO system_tenant VALUES ('other', 'other.example')");
        }
        try (var statement = connection.prepareStatement("INSERT INTO system_tenant VALUES (?, ?)")) {
            statement.setString(1, "target");
            statement.setString(2, "first.example,ops' OR 1=1 --.example");
            statement.executeUpdate();
        }
        return connection;
    }

    public static int findInSet(String value, String values) {
        return List.of(values.split(",", -1)).indexOf(value) + 1;
    }
}
