package com.rndmodgames.futtoboru.screens;

import java.lang.reflect.Proxy;
import java.nio.IntBuffer;

import com.badlogic.gdx.backends.headless.mock.graphics.MockGraphics;
import com.badlogic.gdx.graphics.GL20;

/**
 * Headless stand-ins for building real screens without a window (PT1-03, TEST-01): a GL that answers "fine" to
 * everything and graphics with a window size.
 */
final class HeadlessGl {

    private HeadlessGl() {
    }

    /** headless graphics with a window size (the mock answers 0) */
    static final class SizedGraphics extends MockGraphics {
        private int width;
        private int height;

        void set(int w, int h) {
            width = w;
            height = h;
        }

        @Override
        public int getWidth() {
            return width;
        }

        @Override
        public int getHeight() {
            return height;
        }

        @Override
        public int getBackBufferWidth() {
            return width;
        }

        @Override
        public int getBackBufferHeight() {
            return height;
        }
    }

    /** a GL that does nothing and says yes: shaders compile and link, objects get a name, no errors */
    static GL20 fineGl() {
        return (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> {
                    String name = method.getName();
                    if (("glGetShaderiv".equals(name) || "glGetProgramiv".equals(name)) && args[2] instanceof IntBuffer) {
                        int pname = (Integer) args[1];
                        ((IntBuffer) args[2]).put(0,
                                pname == GL20.GL_COMPILE_STATUS || pname == GL20.GL_LINK_STATUS ? 1 : 0);
                        return null;
                    }
                    if ("glGetIntegerv".equals(name) && args[1] instanceof IntBuffer) {
                        ((IntBuffer) args[1]).put(0, 4096);
                        return null;
                    }
                    Class<?> type = method.getReturnType();
                    if (type == boolean.class) {
                        return false;
                    }
                    if (type == int.class) {
                        if ("glGetError".equals(name)) {
                            return 0;
                        }
                        if ("glCheckFramebufferStatus".equals(name)) {
                            return GL20.GL_FRAMEBUFFER_COMPLETE;
                        }
                        return 1;
                    }
                    if (type == float.class) {
                        return 0f;
                    }
                    if (type == String.class) {
                        return "";
                    }
                    return null;
                });
    }
}
