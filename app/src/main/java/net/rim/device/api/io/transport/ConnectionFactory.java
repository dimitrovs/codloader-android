/*
 * This file is part of codloader, a compatibility layer for running
 * BlackBerry OS 7 .cod applications on the JVM.
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your
 * option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General
 * Public License for more details: <https://www.gnu.org/licenses/>.
 */

package net.rim.device.api.io.transport;

import net.rim.device.api.io.transport.options.TransportTypeOptions;

import javax.microedition.io.HttpConnection;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Opens connections by URL. http/https URLs are backed by a real
 * {@link java.net.HttpURLConnection}; everything else returns null.
 */
public class ConnectionFactory {

    // documented defaults: attemptsLimit 1, retryFactor 1000, timeLimit 1 day
    private int attemptsLimit = 1;
    private long connectionTimeout;
    private long retryFactor = 1000;
    private long timeLimit = 24L * 60 * 60 * 1000;
    private boolean timeoutSupported;
    private boolean endToEndRequired;
    private boolean endToEndDesired;
    private int connectionMode = 3; // ACCESS_READ_WRITE
    private int[] preferredTransportTypes;
    private int[] disallowedTransportTypes;
    private final Map<Integer, TransportTypeOptions> transportOptions = new LinkedHashMap<>();

    public ConnectionFactory() {}

    public ConnectionDescriptor getConnection(String url) {
        if (url == null) return null;
        // strip BlackBerry connection suffix parameters (";deviceside=true" etc.)
        int semi = url.indexOf(';');
        String clean = semi >= 0 ? url.substring(0, semi) : url;
        if (clean.startsWith("http://") || clean.startsWith("https://")) {
            try {
                return new ConnectionDescriptor(new HttpConnectionAdapter(clean), new TransportDescriptor(), url);
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }

    public ConnectionDescriptor getConnection(String url, int transportType, String connectionUID) {
        ConnectionDescriptor cd = getConnection(url);
        if (cd != null && cd.getTransportDescriptor() != null) {
            cd.getTransportDescriptor().setTransportType(transportType);
            cd.getTransportDescriptor().setUid(connectionUID);
        }
        return cd;
    }

    public int getAttemptsLimit() { return attemptsLimit; }
    public long getConnectionTimeout() { return connectionTimeout; }
    public long getRetryFactor() { return retryFactor; }
    public long getTimeLimit() { return timeLimit; }
    public boolean isTimeoutSupported() { return timeoutSupported; }
    public boolean isEndToEndRequired() { return endToEndRequired; }
    public boolean isEndToEndDesired() { return endToEndDesired; }
    public int getConnectionMode() { return connectionMode; }
    public int[] getPreferredTransportTypes() { return preferredTransportTypes; }
    public int[] getDisallowedTransportTypes() { return disallowedTransportTypes; }

    public void setAttemptsLimit(int attemptsLimit) { this.attemptsLimit = attemptsLimit; }
    public void setConnectionTimeout(long timeout) { this.connectionTimeout = timeout; }
    public void setRetryFactor(long retryFactor) { this.retryFactor = retryFactor; }
    public void setTimeLimit(long timeLimit) { this.timeLimit = timeLimit; }
    public void setTimeoutSupported(boolean supported) { this.timeoutSupported = supported; }
    public void setEndToEndRequired(boolean endToEndRequired) { this.endToEndRequired = endToEndRequired; }
    public void setEndToEndDesired(boolean endToEndDesired) { this.endToEndDesired = endToEndDesired; }
    public void setConnectionMode(int connectionMode) { this.connectionMode = connectionMode; }
    public void setPreferredTransportTypes(int[] types) { this.preferredTransportTypes = types; }
    public void setDisallowedTransportTypes(int[] types) { this.disallowedTransportTypes = types; }

    public TransportTypeOptions getTransportTypeOptions(int transportType) {
        return transportOptions.get(transportType);
    }

    public void setTransportTypeOptions(int transportType, TransportTypeOptions options) {
        transportOptions.put(transportType, options);
    }

    /** HttpConnection over java.net.HttpURLConnection; connects lazily on first response/stream access. */
    private static final class HttpConnectionAdapter implements HttpConnection {

        private final String urlString;
        private final URL url;
        private final HttpURLConnection conn;

        HttpConnectionAdapter(String urlString) throws IOException {
            this.urlString = urlString;
            try {
                this.url = new URI(urlString).toURL();
            } catch (Exception e) {
                throw new IOException("bad url: " + urlString, e);
            }
            this.conn = (HttpURLConnection) url.openConnection();
        }

        // ---- pre-connect request configuration ----
        @Override public String getURL() { return urlString; }
        @Override public String getProtocol() { return url.getProtocol(); }
        @Override public String getHost() { return url.getHost(); }
        @Override public int getPort() {
            int p = url.getPort();
            return p >= 0 ? p : ("https".equals(url.getProtocol()) ? 443 : 80);
        }

        @Override public String getRequestMethod() { return conn.getRequestMethod(); }

        @Override public void setRequestMethod(String method) throws IOException {
            try {
                conn.setRequestMethod(method);
                if (POST.equals(method)) conn.setDoOutput(true);
            } catch (java.net.ProtocolException e) {
                throw new IOException(e.getMessage());
            }
        }

        @Override public String getRequestProperty(String key) { return conn.getRequestProperty(key); }

        @Override public void setRequestProperty(String key, String value) {
            conn.setRequestProperty(key, value);
        }

        // ---- response (triggers the actual connection) ----
        @Override public int getResponseCode() throws IOException { return conn.getResponseCode(); }
        @Override public String getResponseMessage() throws IOException { return conn.getResponseMessage(); }
        @Override public long getDate() { return conn.getDate(); }
        @Override public long getExpiration() { return conn.getExpiration(); }
        @Override public long getLastModified() { return conn.getLastModified(); }
        @Override public String getHeaderField(String name) { return conn.getHeaderField(name); }
        // HttpURLConnection's field 0 is the status line; MIDP's field 0 is the first header
        @Override public String getHeaderField(int n) { return conn.getHeaderField(n + 1); }
        @Override public String getHeaderFieldKey(int n) { return conn.getHeaderFieldKey(n + 1); }
        @Override public int getHeaderFieldInt(String name, int def) { return conn.getHeaderFieldInt(name, def); }
        @Override public long getHeaderFieldDate(String name, long def) { return conn.getHeaderFieldDate(name, def); }

        // ---- ContentConnection ----
        @Override public String getType() { return conn.getContentType(); }
        @Override public String getEncoding() { return conn.getContentEncoding(); }
        @Override public long getLength() { return conn.getContentLengthLong(); }

        // ---- streams ----
        @Override public InputStream openInputStream() throws IOException {
            try {
                return conn.getInputStream();
            } catch (IOException e) {
                InputStream err = conn.getErrorStream();
                if (err != null) return err;
                throw e;
            }
        }

        @Override public DataInputStream openDataInputStream() throws IOException {
            return new DataInputStream(openInputStream());
        }

        @Override public OutputStream openOutputStream() throws IOException {
            conn.setDoOutput(true);
            return conn.getOutputStream();
        }

        @Override public DataOutputStream openDataOutputStream() throws IOException {
            return new DataOutputStream(openOutputStream());
        }

        @Override public void close() {
            conn.disconnect();
        }
    }
}
