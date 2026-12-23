/* 文件说明：SystemUseCase 负责系统相关职责。 */

package com.polyauth.service.port.system;

import java.util.List;

/**
 * 子系统登记用例契约。
 */
public interface SystemUseCase {

    /**
     * 注册系统。
     */
    SystemData registerSystem(String systemCode, String systemName, String description);

    /**
     * 查询系统。
     */
    List<? extends SystemData> listSystems();

    /**
     * 获取系统。
     */
    SystemData getSystem(Long systemId);
}
