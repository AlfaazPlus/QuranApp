# GitHub / IzzyOnDroid release APKs must stay byte-reproducible.
# R8 obfuscation changed synthetic method order across identical rebuilds.
# Play Store builds use the play build type and omit this file.
-dontobfuscate
