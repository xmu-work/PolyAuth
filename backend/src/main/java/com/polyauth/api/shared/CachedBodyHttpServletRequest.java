/* 文件说明：CachedBodyHttpServletRequest 负责CachedBodyHttpServletRequest相关职责。 */

package com.polyauth.api.shared;

import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * 缓存请求体，使幂等指纹计算后控制器仍能正常读取请求体。
 */
final class CachedBodyHttpServletRequest extends HttpServletRequestWrapper {

    private final byte[] body;
    private final Charset charset;

    CachedBodyHttpServletRequest(HttpServletRequest request, byte[] body) {
        super(request);
        this.body = body.clone();
        String encoding = request.getCharacterEncoding();
        this.charset = encoding == null ? StandardCharsets.UTF_8 : Charset.forName(encoding);
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    @Override
    public ServletInputStream getInputStream() {
        ByteArrayInputStream input = new ByteArrayInputStream(body);
        return new ServletInputStream() {
            /**
             * 判断当前对象是否满足 isFinished 所描述的条件。
             */
            @Override
            public boolean isFinished() {
                return input.available() == 0;
            }

            /**
             * 判断当前对象是否满足 isReady 所描述的条件。
             */
            @Override
            public boolean isReady() {
                return true;
            }

            /**
             * 更新目标属性并保持状态一致。
             */
            @Override
            public void setReadListener(ReadListener readListener) {
                throw new UnsupportedOperationException("异步读取未启用");
            }

            /**
             * 读取目标数据并返回给调用方。
             */
            @Override
            public int read() {
                return input.read();
            }

            /**
             * 读取目标数据并返回给调用方。
             */
            @Override
            public int read(byte[] bytes, int offset, int length) {
                return input.read(bytes, offset, length);
            }
        };
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    @Override
    public BufferedReader getReader() {
        return new BufferedReader(new InputStreamReader(getInputStream(), charset));
    }
}
