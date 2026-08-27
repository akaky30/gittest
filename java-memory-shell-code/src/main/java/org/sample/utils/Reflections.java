package org.sample.utils;

import javax.servlet.ServletContext;
import javax.servlet.ServletRequest;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class Reflections {

    public static Object getField(Object obj, String name) throws Exception {
        Field f = findField(obj.getClass(), name);
        if (f == null) throw new NoSuchFieldException(name);
        f.setAccessible(true);
        return f.get(obj);
    }

    public static void setField(Object obj, String name, Object value) throws Exception {
        Field f = findField(obj.getClass(), name);
        if (f == null) throw new NoSuchFieldException(name);
        f.setAccessible(true);
        f.set(obj, value);
    }

    private static Field findField(Class<?> clazz, String name) {
        Class<?> c = clazz;
        while (c != null && c != Object.class) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {}
            c = c.getSuperclass();
        }
        return null;
    }

    public static Object invokeMethod(Object obj, String name, Class<?>[] paramTypes,
                                       Object... args) throws Exception {
        Method m = findMethod(obj.getClass(), name, paramTypes);
        if (m == null) throw new NoSuchMethodException(name);
        m.setAccessible(true);
        return m.invoke(obj, args);
    }

    private static Method findMethod(Class<?> clazz, String name, Class<?>[] paramTypes) {
        Class<?> c = clazz;
        while (c != null && c != Object.class) {
            try {
                Method m = c.getDeclaredMethod(name, paramTypes);
                m.setAccessible(true);
                return m;
            } catch (NoSuchMethodException ignored) {}
            c = c.getSuperclass();
        }
        return null;
    }

    public static Object getStandardContext(ServletRequest req) throws Exception {
        try {
            Object request = req;
            try {
                request = getField(request, "request");
            } catch (NoSuchFieldException e) {}

            try {
                return getField(request, "context");
            } catch (NoSuchFieldException e) {}

            Object mappingData = getField(request, "mappingData");
            return getField(mappingData, "context");
        } catch (Exception e) {
            try {
                ServletContext ctx = req.getServletContext();
                return getStandardContext(ctx);
            } catch (Exception e2) {
                throw new RuntimeException("Cannot extract StandardContext from request", e);
            }
        }
    }

    public static Object getStandardContext(ServletContext ctx) throws Exception {
        Object contextFacade = ctx;
        Object applicationContext = getField(contextFacade, "context");
        return getField(applicationContext, "context");
    }

    @SuppressWarnings("unchecked")
    public static Object getStandardContextFromThread() throws Exception {
        ThreadGroup group = Thread.currentThread().getThreadGroup();
        Thread[] threads;

        try {
            Field threadsField = ThreadGroup.class.getDeclaredField("threads");
            threadsField.setAccessible(true);
            threads = (Thread[]) threadsField.get(group);
        } catch (Exception e) {
            java.util.Set<Thread> allThreads = Thread.getAllStackTraces().keySet();
            threads = allThreads.toArray(new Thread[0]);
        }

        for (Thread t : threads) {
            try {
                Field target = t.getClass().getDeclaredField("target");
                target.setAccessible(true);
                Object r = target.get(t);

                for (int depth = 0; depth < 20; depth++) {
                    try {
                        Object standardContext = getField(r, "context");
                        String className = standardContext.getClass().getName();
                        if (className.endsWith("StandardContext")) {
                            return standardContext;
                        }
                    } catch (Exception ignored) {}
                    try {
                        r = getField(r, "this$0");
                    } catch (Exception e2) {
                        break;
                    }
                }
            } catch (Exception ignored) {}
        }
        throw new RuntimeException("Cannot find StandardContext on any thread");
    }

    public static Object createFilterDef(String name, Object filterInstance) throws Exception {
        Class<?> filterDefClass = Class.forName("org.apache.catalina.deploy.FilterDef");
        Object filterDef = filterDefClass.newInstance();
        invokeMethod(filterDef, "setFilter", new Class<?>[]{javax.servlet.Filter.class}, filterInstance);
        invokeMethod(filterDef, "setFilterName", new Class<?>[]{String.class}, name);
        invokeMethod(filterDef, "setFilterClass",
                new Class<?>[]{String.class}, filterInstance.getClass().getName());
        return filterDef;
    }

    public static Object createFilterMap(String filterName, String urlPattern) throws Exception {
        Class<?> filterMapClass = Class.forName("org.apache.catalina.deploy.FilterMap");
        Object filterMap = filterMapClass.newInstance();
        invokeMethod(filterMap, "setFilterName", new Class<?>[]{String.class}, filterName);
        invokeMethod(filterMap, "addURLPattern", new Class<?>[]{String.class}, urlPattern);
        return filterMap;
    }
}
