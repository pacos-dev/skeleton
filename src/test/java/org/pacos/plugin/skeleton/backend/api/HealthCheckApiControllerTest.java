package org.pacos.plugin.skeleton.backend.api;

import org.junit.jupiter.api.Test;
import org.pacos.base.api.RequiresApiPermission;
import org.pacos.base.security.PermissionScope;
import org.pacos.plugin.skeleton.security.ToDoPermissions;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class HealthCheckApiControllerTest {

    @Test
    public void whenInspectIsAliveThenRequireApiPermission() throws NoSuchMethodException {
        RequiresApiPermission annotation = HealthCheckApiController.class.getMethod("isAlive")
                .getAnnotation(RequiresApiPermission.class);
        assertNotNull(annotation);
        assertEquals(ToDoPermissions.API_ALIVE.getKey(), annotation.value());
        assertEquals(PermissionScope.API, ToDoPermissions.API_ALIVE.getScope());
    }

    @Test
    public void whenCallIsAliveThenReturnTrue() {
        ResponseEntity<Boolean> alive = new HealthCheckApiController().isAlive();
        assertEquals(Boolean.TRUE, alive.getBody());
    }
}
