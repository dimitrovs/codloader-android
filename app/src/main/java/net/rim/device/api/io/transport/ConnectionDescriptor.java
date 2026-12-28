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

import javax.microedition.io.Connection;

public class ConnectionDescriptor {

    private Connection connection;
    private TransportDescriptor transportDescriptor;
    private String url;

    public ConnectionDescriptor(Connection connection, TransportDescriptor transportDescriptor) {
        this(connection, transportDescriptor, null);
    }

    public ConnectionDescriptor(Connection connection, TransportDescriptor transportDescriptor, String url) {
        this.connection = connection;
        this.transportDescriptor = transportDescriptor;
        this.url = url;
    }

    public Connection getConnection() {
        return connection;
    }

    public void setConnection(Connection connection) {
        this.connection = connection;
    }

    public TransportDescriptor getTransportDescriptor() {
        return transportDescriptor;
    }

    public void setTransportDescriptor(TransportDescriptor transportDescriptor) {
        this.transportDescriptor = transportDescriptor;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }
}
