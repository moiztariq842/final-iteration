package edu.persianlearningapp.verification;

import edu.persianlearningapp.businesslayer.IBusinessFacade;
import edu.persianlearningapp.contract.RemotePersianLearningFacade;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.ServerSocket;
import java.util.ArrayList;
import java.util.List;

/**
 * Hand-written stand-ins for the collaborators of the RMI layer. They are built with
 * java.lang.reflect.Proxy so no mocking framework is needed (the SRS forbids Mockito).
 */
final class Stubs {

    /** What a stub does when one of its methods is called. */
    interface Answer {
        Object answer(Method method, Object[] args) throws Throwable;
    }

    private Stubs() {
    }

    /** A business facade whose every method is answered by {@code answer}. */
    static IBusinessFacade businessFacade(Answer answer) {
        return (IBusinessFacade) Proxy.newProxyInstance(Stubs.class.getClassLoader(),
                new Class<?>[] { IBusinessFacade.class }, handler(answer));
    }

    /** A remote facade stub for client-side tests (it is never exported over RMI). */
    static RemotePersianLearningFacade remoteFacade(Answer answer) {
        return (RemotePersianLearningFacade) Proxy.newProxyInstance(Stubs.class.getClassLoader(),
                new Class<?>[] { RemotePersianLearningFacade.class }, handler(answer));
    }

    private static InvocationHandler handler(Answer answer) {
        return (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                switch (method.getName()) {
                    case "equals":
                        return proxy == args[0];
                    case "hashCode":
                        return System.identityHashCode(proxy);
                    default:
                        return "stub";
                }
            }
            return answer.answer(method, args == null ? new Object[0] : args);
        };
    }

    /** A neutral value of the method's return type (null, false, 0, or an empty list). */
    static Object neutral(Method method) {
        Class<?> type = method.getReturnType();
        if (type == void.class) {
            return null;
        }
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == long.class) {
            return 0L;
        }
        if (type == double.class) {
            return 0.0;
        }
        if (List.class.isAssignableFrom(type)) {
            return new ArrayList<Object>();
        }
        return null;
    }

    /** A TCP port that is free right now (used so tests never clash with a running server). */
    static int freePort() throws Exception {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }
}
