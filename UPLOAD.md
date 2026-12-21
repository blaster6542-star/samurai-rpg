# Publishing the prepared source

1. Create an empty GitHub repository, for example `samurai-rpg`. The prepared tree
   already contains a README, `.gitignore`, and GPLv3 `LICENSE`.
2. Upload the **contents** of this source directory, preserving the directory
   structure. The ZIP has a single outer directory; extract it before using the
   GitHub web upload screen. Keep the Gradle wrapper JARs and legal notices.
3. Commit the tree and create the `v1.0.7` tag at that commit. Keep this tag fixed
   for people who received the corresponding 1.0.7 binaries.
4. Put a link to the tagged source tree or its source ZIP next to the 1.0.7 binary
   download. A separate GitHub host is permitted; the source location must be clear
   and access must be equivalent to the binary download.
5. Set the download site's license to **GNU GPL version 3 only** consistently
   with this publication. The prepared license-corrected JARs contain the updated
   license metadata and full GPL notice. They have new hashes; preserve the
   originals as history rather than confusing the two artifacts.

Suggested English download-page text, after replacing the bracketed URL:

> Source code for Samurai RPG Class 1.0.7, including its NeoForge, Fabric, and Forge
> ports and build instructions, is available at [link to your v1.0.7 source tag].
> Samurai's original code and resources are licensed under GNU GPL version 3 only.
> Third-party dependencies retain their own licenses.

No repository URL is prefilled because a GitHub destination has not been chosen.
This prepared archive does not upload anything or change the existing mod listing.
For later releases, publish the matching source snapshot and update the download
link for that version. Do not replace an old tag with newer code.
