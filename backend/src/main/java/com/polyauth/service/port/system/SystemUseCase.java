package com.polyauth.service.port.system;

import java.util.List;

/**
 * 子系统登记用例契约。
 */
public interface SystemUseCase {

    SystemData registerSystem(String systemCode, String systemName, String description);

    List<? extends SystemData> listSystems();

    SystemData getSystem(Long systemId);
}
