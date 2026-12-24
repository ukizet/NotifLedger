{
  inputs,
  pkgs,
  config,
  lib,
  ...
}: {
  android = {
    enable = true;
    platforms.version = ["37.1"];
    buildTools.version = ["36.0.0"];
    platformTools.version = "37.0.3";
    emulator.enable = false;
  };
  languages.java = {
    enable = true;
    jdk.package = pkgs.jdk17;
  };
  languages.kotlin.enable = true;
  packages = with pkgs; [
    git
    gradle
  ];
  scripts.build.exec = "./gradlew assembleDebug";
  scripts.install.exec = "./gradlew installDebug";
  scripts.clear.exec = ": > local.properties";
  enterShell = ''
    export NIXPKGS_ALLOW_UNFREE=1
    export PATH="$ANDROID_SDK_ROOT/platform-tools:$ANDROID_SDK_ROOT/build-tools/36.0.0:$PATH"
    export GRADLE_OPTS="-Dorg.gradle.project.android.aapt2FromMavenOverride=$ANDROID_HOME/build-tools/36.0.0/aapt2"
    export GRADLE_USER_HOME="$PWD/.gradle-user-home"
  '';
}
