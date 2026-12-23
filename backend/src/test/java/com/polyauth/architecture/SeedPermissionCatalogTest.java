/* 文件说明：自动化测试：验证初始化数据权限目录相关行为与边界约束。 */

package com.polyauth.architecture;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 校验初始化数据 seed.sql 符合登录权限与菜单级只读 API 归并约束。
 */
class SeedPermissionCatalogTest {

    private static final Pattern API_ROW_PATTERN = Pattern.compile(
            "\\((\\d+),\\s*1,\\s*(\\d+),\\s*'([A-Z0-9_]+)',\\s*'[^']+',\\s*'([^']+)',\\s*'([A-Z]+)'");

    /**
     * 验证每个预置系统都具备独立登录权限（且 action=ALL，不被 DATA_VIEW 隐式展开）。
     */
    @Test
    @DisplayName("FR-36 seed.sql 预置各系统登录权限")
    void seedDefinesExplicitSystemLoginPermissions() throws IOException {
        String sql = readSeedSql();

        assertThat(sql).containsPattern("\\(10000,\\s*1,\\s*NULL,\\s*'ADMIN_LOGIN',\\s*'登录管理后台',\\s*'MENU',\\s*NULL,\\s*'ALL'");
        assertThat(sql).containsPattern("\\(40000,\\s*2,\\s*NULL,\\s*'COURSE_LOGIN',\\s*'登录课程项目管理系统',\\s*'MENU',\\s*NULL,\\s*'ALL'");
    }

    /**
     * 验证除敏感信息明文查看外，管理后台所有只读 GET API 均归并至对应菜单权限，不再拆分多余读按钮权限。
     */
    @Test
    @DisplayName("FR-17 seed.sql 只读查询 API 归并至对应菜单权限")
    void seedMapsReadOnlyApisDirectlyToMenuPermissions() throws IOException {
        String sql = readSeedSql();
        List<Long> menuIds = List.of(10002L, 10003L, 10004L, 10005L, 10006L, 10008L);

        Matcher matcher = API_ROW_PATTERN.matcher(sql);
        int checkedReadApis = 0;
        while (matcher.find()) {
            long permissionId = Long.parseLong(matcher.group(2));
            String apiCode = matcher.group(3);
            String httpMethod = matcher.group(5);
            if (!"GET".equals(httpMethod) || "USER_SENSITIVE_VIEW".equals(apiCode)) {
                continue;
            }
            checkedReadApis += 1;
            assertThat(menuIds)
                    .as("只读 API %s 应直接映射到菜单权限而非独立读按钮权限 %d", apiCode, permissionId)
                    .contains(permissionId);
        }

        assertThat(checkedReadApis).isGreaterThanOrEqualTo(18);
        assertThat(sql).doesNotContain("(20001, 1,");
        assertThat(sql).doesNotContain("(20018, 1,");
        assertThat(sql).doesNotContain("(20023, 1,");
        assertThat(sql).doesNotContain("(20029, 1,");
    }

    /**
     * 读取目标数据并返回给调用方。
     */
    private String readSeedSql() throws IOException {
        Path workingDirectory = Path.of(System.getProperty("user.dir"));
        Path seedPath = Files.exists(workingDirectory.resolve("src/main/resources/db/seed.sql"))
                ? workingDirectory.resolve("src/main/resources/db/seed.sql")
                : workingDirectory.resolve("backend/src/main/resources/db/seed.sql");
        return Files.readString(seedPath, StandardCharsets.UTF_8);
    }
}
