# 0013 — Independent application roots

Accepted for [Iteration 4](../iteration-4.md).

A browser build needs a Node toolchain alongside the existing Java application. Use one Git history with independent backend Maven and frontend npm roots. Keep Compose, PostgreSQL initialization, credential provisioning, documentation and CI at repository level. Compose builds only backend/. Existing project, volume and secret paths stay stable. Run Maven inside backend/ so resource names and Liquibase identity remain unchanged.

Separate repositories would complicate atomic contract updates. A Maven-managed Node build would unnecessarily couple local tools and releases. CI must therefore select each working directory explicitly.
