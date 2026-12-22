package com.polyauth.service.functional.constraint;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 约束违规提示文案测试：使用角色名称并给出可执行的修复建议。
 */
class ConstraintViolationFormatterTest {

    private final Function<Long, String> labels =
            id -> "角色「" + (id == 13L ? "教师" : "学生") + "」";

    /**
     * 验证互斥提示包含冲突角色名称和“去掉一个冲突角色”建议。
     */
    @Test
    @DisplayName("互斥违规提示冲突角色名称与处理建议")
    void mutexMessageUsesNamesAndRemediation() {
        ConstraintViolation violation = new ConstraintViolation(
                1L, ConstraintType.MUTEX, "目标互斥", Set.of(13L, 14L));

        String message = ConstraintViolationFormatter.format(violation, labels);

        assertThat(message)
                .contains("角色「教师」", "角色「学生」", "请去掉其中一个冲突角色")
                .doesNotContain("13", "14");
    }

    /**
     * 验证共现缺失提示前置角色名称与两种处理建议。
     */
    @Test
    @DisplayName("共现缺失提示前置角色名称与处理建议")
    void coexistenceMessageUsesNamesAndRemediation() {
        ConstraintViolation violation = new ConstraintViolation(
                2L, ConstraintType.COEXISTENCE, "目标共现", Set.of(13L));

        String message = ConstraintViolationFormatter.format(violation, labels);

        assertThat(message)
                .contains("角色「教师」", "请补上前置角色，或收回依赖该前置条件的角色")
                .doesNotContain("13");
    }
}
