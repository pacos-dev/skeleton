package org.pacos.plugin.skeleton.architecture;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.transaction.annotation.Transactional;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

class PersistenceArchitectureTest {

    private static final String BASE_PACKAGE = "org.pacos.plugin.skeleton";
    private static final String ENTITY_MANAGER_FACTORY = "skeletonEntityManagerFactory";
    private static final String PERSISTENCE_UNIT = "skeletonModule";
    private static final String TRANSACTION_MANAGER = "skeletonTransactionManager";

    @Test
    void whenEntityManagerIsInjectedThenSkeletonPersistenceUnitMustBeSelected() {
        List<String> violations = new ArrayList<>();

        for (Class<?> applicationClass : applicationClasses()) {
            validateEntityManagerFields(applicationClass, violations);
            validateEntityManagerConstructors(applicationClass, violations);
            validateEntityManagerBeanMethods(applicationClass, violations);
        }

        assertTrue(violations.isEmpty(), () -> String.join(System.lineSeparator(), violations));
    }

    @Test
    void whenTransactionIsDeclaredThenSkeletonTransactionManagerMustBeSelected() {
        List<String> violations = new ArrayList<>();

        for (Class<?> applicationClass : applicationClasses()) {
            validateTransactionManager(applicationClass, applicationClass.getName(), violations);

            for (Method method : applicationClass.getDeclaredMethods()) {
                validateTransactionManager(
                        method,
                        applicationClass.getName() + "#" + method.getName(),
                        violations
                );
            }
        }

        assertTrue(violations.isEmpty(), () -> String.join(System.lineSeparator(), violations));
    }

    private List<Class<?>> applicationClasses() {
        List<Class<?>> applicationClasses = new ArrayList<>();

        new ClassFileImporter().importPackages(BASE_PACKAGE).forEach(javaClass -> {
            String className = javaClass.getName();
            if (!className.endsWith("package-info") && !className.endsWith("module-info")) {
                Class<?> applicationClass = loadClass(className);
                if (isApplicationClass(applicationClass)) {
                    applicationClasses.add(applicationClass);
                }
            }
        });

        return applicationClasses;
    }

    private boolean isApplicationClass(Class<?> applicationClass) {
        return !applicationClass.getProtectionDomain()
                .getCodeSource()
                .getLocation()
                .toString()
                .contains("test-classes");
    }

    private Class<?> loadClass(String className) {
        try {
            return Class.forName(className, false, Thread.currentThread().getContextClassLoader());
        } catch (ClassNotFoundException exception) {
            throw new IllegalStateException("Unable to load application class " + className, exception);
        }
    }

    private void validateEntityManagerFields(Class<?> applicationClass, List<String> violations) {
        for (Field field : applicationClass.getDeclaredFields()) {
            if (field.getType() == EntityManager.class && isInjectionPoint(field)) {
                validateEntityManagerInjection(field, applicationClass.getName() + "#" + field.getName(), violations);
            }
        }
    }

    private void validateEntityManagerConstructors(Class<?> applicationClass, List<String> violations) {
        for (Constructor<?> constructor : applicationClass.getDeclaredConstructors()) {
            Parameter[] parameters = constructor.getParameters();
            for (int index = 0; index < parameters.length; index++) {
                if (parameters[index].getType() == EntityManager.class) {
                    validateEntityManagerInjection(
                            parameters[index],
                            applicationClass.getName() + " constructor parameter " + index,
                            violations
                    );
                }
            }
        }
    }

    private void validateEntityManagerBeanMethods(Class<?> applicationClass, List<String> violations) {
        for (Method method : applicationClass.getDeclaredMethods()) {
            if (!isInjectionMethod(method)) {
                continue;
            }

            Parameter[] parameters = method.getParameters();
            for (int index = 0; index < parameters.length; index++) {
                if (parameters[index].getType() == EntityManager.class) {
                    validateEntityManagerInjection(
                            parameters[index],
                            applicationClass.getName() + "#" + method.getName() + " parameter " + index,
                            violations
                    );
                }
            }
        }
    }

    private boolean isInjectionPoint(AnnotatedElement element) {
        return element.isAnnotationPresent(PersistenceContext.class)
                || element.isAnnotationPresent(Qualifier.class)
                || element.isAnnotationPresent(Autowired.class)
                || hasAnnotation(element, "jakarta.inject.Inject")
                || hasAnnotation(element, "jakarta.annotation.Resource");
    }

    private boolean isInjectionMethod(Method method) {
        return method.isAnnotationPresent(Bean.class)
                || method.isAnnotationPresent(Autowired.class)
                || method.isAnnotationPresent(PersistenceContext.class)
                || hasAnnotation(method, "jakarta.inject.Inject")
                || hasAnnotation(method, "jakarta.annotation.Resource");
    }

    private boolean hasAnnotation(AnnotatedElement element, String annotationName) {
        for (var annotation : element.getAnnotations()) {
            if (annotation.annotationType().getName().equals(annotationName)) {
                return true;
            }
        }
        return false;
    }

    private void validateEntityManagerInjection(
            AnnotatedElement injectionPoint,
            String location,
            List<String> violations
    ) {
        PersistenceContext persistenceContext = injectionPoint.getAnnotation(PersistenceContext.class);
        if (persistenceContext != null) {
            if (!PERSISTENCE_UNIT.equals(persistenceContext.unitName())) {
                violations.add(location + " must use @PersistenceContext(unitName = \"" + PERSISTENCE_UNIT + "\")");
            }
            return;
        }

        Qualifier qualifier = injectionPoint.getAnnotation(Qualifier.class);
        if (qualifier == null || !ENTITY_MANAGER_FACTORY.equals(qualifier.value())) {
            violations.add(location + " must use @Qualifier(\"" + ENTITY_MANAGER_FACTORY + "\")");
        }
    }

    private void validateTransactionManager(
            AnnotatedElement element,
            String location,
            List<String> violations
    ) {
        Transactional transactional = element.getAnnotation(Transactional.class);
        if (transactional == null) {
            return;
        }

        String transactionManager = transactional.transactionManager().isBlank()
                ? transactional.value()
                : transactional.transactionManager();

        if (!TRANSACTION_MANAGER.equals(transactionManager)) {
            violations.add(location + " must use @Transactional(transactionManager = \"" + TRANSACTION_MANAGER + "\")");
        }
    }
}
