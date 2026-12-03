# Maintainer release procedure

1. Review the compatibility notes and privacy behaviour for the intended version.
2. Confirm the project mailbox and configure `feedback_config.xml`.
3. Keep the signing key private. Create an encrypted, portable backup on a separate device before relying on future updates. The local Windows-protected password file alone is not a portable backup.
4. Update versionName/versionCode, version title and output filenames.
5. Build and verify all three APKs with the same release certificate.
6. Confirm production builds ignore `demo`, `previewCall` and `verifyProtocol` extras, and that the companion package/component/permission names match the main package.
7. Check installation, first-run readiness, permission setup, default-role behaviour and the desired vehicle call flows. Use agreed test calls only.
8. Include only the three APKs, public certificate, checksum list, documentation and an allowlisted source archive. Do not copy the development workspace wholesale.
9. Inspect archive members for private keys, passwords, device logs, manufacturer APKs, screenshots with real contacts or personal computer paths.
10. Review the actual release files and validation report, then publish only after the owner has approved that concrete result.

The MIT licence covers the project source. No claim is made that the project name has undergone a comprehensive trademark clearance or that this checklist is a legal review of a future website.
