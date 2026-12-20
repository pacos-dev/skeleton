package org.pacos.plugin.skeleton.backend.automation;

import org.junit.jupiter.api.Test;
import org.pacos.base.automation.ProcessVariableManager;
import org.pacos.plugin.skeleton.backend.ToDoProxy;
import org.pacos.plugin.skeleton.backend.todo.ToDoService;
import org.pacos.plugin.skeleton.backend.todo.dto.ToDoDTO;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NewTodoExecutionBlockTest {

    @Test
    void whenExecuteThenPublishDeclaredTodoId() throws Exception {
        ToDoProxy proxy = mock(ToDoProxy.class);
        ToDoService service = mock(ToDoService.class);
        ProcessVariableManager variables = mock(ProcessVariableManager.class);
        when(proxy.getToDoService()).thenReturn(service);
        when(service.saveNewToDo(any(ToDoDTO.class))).thenReturn(42);
        NewTodoExecutionBlock block = new NewTodoExecutionBlock(proxy);

        block.execute(variables, new ToDoRecord("Task", true, 1), List.of());

        assertEquals("newToDoItem", block.basicData().blockType());
        assertEquals("todo_id", block.basicData().resultVariables()[0].name());
        assertEquals(ToDoRecord.class, block.blockForm().beanClass());
        verify(variables).setVariable("todo_id", 42);
    }
}
