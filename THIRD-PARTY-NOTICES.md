# Third-party software

The application JAR includes:

- MySQL Connector/J 9.2.0, Oracle and/or its affiliates. GNU General Public License version 2 with the Universal FOSS Exception. License and third-party notices are included in `LICENSE` inside the JAR. See https://dev.mysql.com/doc/connector-j/en/connector-j-licensing.html and https://www.mysql.com/about/legal/licensing/foss-exception/.
- FlatLaf 3.5.4, FormDev Software GmbH. Apache License 2.0. See https://github.com/JFormDesigner/FlatLaf/blob/main/LICENSE. Its license is also included in the dependency JAR metadata.
- Protocol Buffers Java 4.29.0, Google LLC, a transitive Connector/J dependency. BSD 3-Clause license. See https://github.com/protocolbuffers/protobuf/blob/v29.0/LICENSE.

The Windows runtime is generated from Microsoft Build of OpenJDK 21.0.9. OpenJDK is distributed under GPLv2 with the Classpath Exception. Runtime module licenses are retained in `runtime/legal`. See https://www.microsoft.com/openjdk.

JUnit and H2 are test-only dependencies and are not included in the application distribution. MySQL Server is a separately installed prerequisite; it is not part of the distributable ZIP.
