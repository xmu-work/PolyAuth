/* 文件说明：SensitiveUserVO 接口数据模型，用于在 HTTP 边界传递SensitiveUser相关字段。 */

package com.polyauth.api.admin.vo;

import com.polyauth.service.port.account.SensitiveUserView;
import lombok.Data;

/**
 * 敏感用户明文 API 响应视图。
 */
@Data
public class SensitiveUserVO {

    private Long id;
    private String userNo;
    private String realName;
    private String phone;

    /**
     * 将授权明文视图转换为 API VO。
     */
    public static SensitiveUserVO from(SensitiveUserView view) {
        SensitiveUserVO vo = new SensitiveUserVO();
        vo.setId(view.getId());
        vo.setUserNo(view.getUserNo());
        vo.setRealName(view.getRealName());
        vo.setPhone(view.getPhone());
        return vo;
    }
}
