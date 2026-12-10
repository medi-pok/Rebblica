pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { google(); mavenCentral() } }
rootProject.name = "persona"
include(":app")
include(":lib")
project(":lib").projectDir = file("llama.cpp/examples/llama.android/lib")
