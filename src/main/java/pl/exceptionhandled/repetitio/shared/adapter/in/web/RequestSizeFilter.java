package pl.exceptionhandled.repetitio.shared.adapter.in.web;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RequestSizeFilter extends OncePerRequestFilter {
    private static final int MAXIMUM_BYTES = 262144;
    private final SecurityProblems problems;

    public RequestSizeFilter(SecurityProblems problems) {
        this.problems = problems;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (request.getContentLengthLong() > MAXIMUM_BYTES) {
            problems.write(response, 413, "Request body is too large.");
            return;
        }
        byte[] body = request.getInputStream().readNBytes(MAXIMUM_BYTES + 1);
        if (body.length > MAXIMUM_BYTES) {
            problems.write(response, 413, "Request body is too large.");
            return;
        }
        chain.doFilter(new HttpServletRequestWrapper(request) {
            @Override
            public ServletInputStream getInputStream() {
                return new BodyInputStream(body);
            }
        }, response);
    }

    private static final class BodyInputStream extends ServletInputStream {
        private final ByteArrayInputStream input;

        private BodyInputStream(byte[] body) {
            input = new ByteArrayInputStream(body);
        }

        @Override public int read() { return input.read(); }
        @Override public boolean isFinished() { return input.available() == 0; }
        @Override public boolean isReady() { return true; }
        @Override public void setReadListener(ReadListener listener) {
            throw new UnsupportedOperationException("Asynchronous request reads are not supported.");
        }
    }
}
