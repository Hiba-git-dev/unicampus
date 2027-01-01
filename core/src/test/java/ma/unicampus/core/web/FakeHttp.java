package ma.unicampus.core.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Faux objets HTTP pour les tests de la couche web, sans Mockito :
 * l'agent inline de Mockito ne s'attache pas sur certains JDK 21,
 * ces fakes déterministes évitent toute dépendance à l'environnement.
 */
public final class FakeHttp {

    private FakeHttp() {
    }

    public static final class Session {
        public final Map<String, Object> attributes = new HashMap<>();
        public final HttpSession proxy = proxy(HttpSession.class, (method, args) -> switch (method) {
            case "getAttribute" -> attributes.get((String) args[0]);
            case "setAttribute" -> {
                attributes.put((String) args[0], args[1]);
                yield null;
            }
            case "removeAttribute" -> {
                attributes.remove((String) args[0]);
                yield null;
            }
            default -> defaultValue(method);
        });
    }

    public static final class Request {
        public final Map<String, String> parameters = new HashMap<>();
        public final Map<String, Object> attributes = new HashMap<>();
        public final Set<String> roles = new HashSet<>();
        public Session session;
        public String servletPath = "/accueil";
        public String contextPath = "/core";
        public String requestUri = "/core/accueil";
        public String method = "GET";
        public Locale locale = Locale.FRENCH;
        public Dispatcher dispatcher = new Dispatcher();
        public Part part;
        public java.security.Principal principal;
        public final HttpServletRequest proxy = proxy(HttpServletRequest.class, (methodName, args) -> switch (methodName) {
            case "getParameter" -> parameters.get((String) args[0]);
            case "getAttribute" -> attributes.get((String) args[0]);
            case "setAttribute" -> {
                attributes.put((String) args[0], args[1]);
                yield null;
            }
            case "removeAttribute" -> {
                attributes.remove((String) args[0]);
                yield null;
            }
            case "getSession" -> {
                boolean create = args == null || args.length == 0 || Boolean.TRUE.equals(args[0]);
                if (session == null && create) {
                    session = new Session();
                }
                yield session == null ? null : session.proxy;
            }
            case "isUserInRole" -> roles.contains((String) args[0]);
            case "getServletPath" -> servletPath;
            case "getContextPath" -> contextPath;
            case "getRequestURI" -> requestUri;
            case "getMethod" -> method;
            case "getLocale" -> locale;
            case "getRequestDispatcher" -> dispatcher.proxy;
            case "getPart" -> part;
            case "getUserPrincipal" -> principal;
            default -> defaultValue(methodName);
        });

        public Request withSession() {
            session = new Session();
            return this;
        }
    }

    public static final class Response {
        public final Map<String, String> headers = new HashMap<>();
        public Integer error;
        public String redirect;
        public String contentType;
        public int contentLength;
        public final ByteArrayOutputStream body = new ByteArrayOutputStream();
        public final HttpServletResponse proxy = proxy(HttpServletResponse.class, (method, args) -> switch (method) {
            case "setHeader", "addHeader" -> {
                headers.put((String) args[0], (String) args[1]);
                yield null;
            }
            case "sendError" -> {
                error = (Integer) args[0];
                yield null;
            }
            case "sendRedirect" -> {
                redirect = (String) args[0];
                yield null;
            }
            case "setContentType" -> {
                contentType = (String) args[0];
                yield null;
            }
            case "setContentLength" -> {
                contentLength = (Integer) args[0];
                yield null;
            }
            case "getOutputStream" -> new ServletOutputStream() {
                @Override public boolean isReady() { return true; }
                @Override public void setWriteListener(WriteListener listener) { }
                @Override public void write(int b) { body.write(b); }
            };
            default -> defaultValue(method);
        });
    }

    public static final class Chain {
        public boolean called;
        public final FilterChain proxy = proxy(FilterChain.class, (method, args) -> {
            if ("doFilter".equals(method)) {
                called = true;
            }
            return null;
        });
    }

    public static final class Dispatcher {
        public boolean forwarded;
        public final RequestDispatcher proxy = proxy(RequestDispatcher.class, (method, args) -> {
            if ("forward".equals(method)) {
                forwarded = true;
            }
            return null;
        });
    }

    public static Part part(String fileName, byte[] content) {
        return proxy(Part.class, (method, args) -> switch (method) {
            case "getSubmittedFileName" -> fileName;
            case "getSize" -> (long) content.length;
            case "getInputStream" -> new ByteArrayInputStream(content);
            case "getName" -> "fichier";
            default -> defaultValue(method);
        });
    }

    private interface Handler {
        Object handle(String method, Object[] args);
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, Handler handler) {
        return (T) Proxy.newProxyInstance(FakeHttp.class.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) -> switch (method.getName()) {
                    case "toString" -> "Fake" + type.getSimpleName();
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> handler.handle(method.getName(), args);
                });
    }

    private static Object defaultValue(String method) {
        return switch (method) {
            case "isSecure", "isRequestedSessionIdValid" -> false;
            default -> null;
        };
    }
}
