require "xcodeproj"
require "fileutils"

project_path = File.join(__dir__, "iosApp.xcodeproj")
FileUtils.rm_rf(project_path)
project = Xcodeproj::Project.new(project_path)
target = project.new_target(:application, "iosApp", :ios, "15.0")

group = project.main_group.new_group("iosApp", "iosApp")
swift = group.new_file("iOSApp.swift")
plist = group.new_file("Info.plist")
entitlements = group.new_file("iosApp.entitlements")
assets = group.new_file("Assets.xcassets")
target.source_build_phase.add_file_reference(swift)
target.resources_build_phase.add_file_reference(assets)

phase = target.new_shell_script_build_phase("Build Compose framework")
phase.shell_script = <<~SH
  cd "$SRCROOT/.."
  ./gradlew :composeApp:embedAndSignAppleFrameworkForXcode
SH
phase.always_out_of_date = "1"
target.build_phases.delete(phase)
target.build_phases.insert(0, phase)

target.build_configurations.each do |config|
  if config.name == "Debug"
    config.build_settings["PRODUCT_BUNDLE_IDENTIFIER"] = "uz.tarmoqda.tarmoqda.kmp.dev"
    config.build_settings["TARMOQDA_API_ENVIRONMENT"] = "development"
  else
    config.build_settings["PRODUCT_BUNDLE_IDENTIFIER"] = "uz.tarmoqda.tarmoqda.kmp"
    config.build_settings["TARMOQDA_API_ENVIRONMENT"] = "production"
  end
  config.build_settings["INFOPLIST_FILE"] = "iosApp/Info.plist"
  config.build_settings["CODE_SIGN_ENTITLEMENTS"] = "iosApp/iosApp.entitlements"
  config.build_settings["ASSETCATALOG_COMPILER_APPICON_NAME"] = "AppIcon"
  config.build_settings["IPHONEOS_DEPLOYMENT_TARGET"] = "15.0"
  config.build_settings["SWIFT_VERSION"] = "5.0"
  config.build_settings["MARKETING_VERSION"] = "0.1.0"
  config.build_settings["CURRENT_PROJECT_VERSION"] = "1"
  config.build_settings["CODE_SIGN_STYLE"] = "Automatic"
  config.build_settings["ENABLE_USER_SCRIPT_SANDBOXING"] = "NO"
  config.build_settings["EXCLUDED_ARCHS[sdk=iphonesimulator*]"] = "x86_64"
  config.build_settings["FRAMEWORK_SEARCH_PATHS"] = ["$(inherited)", "$(TARGET_BUILD_DIR)"]
end

project.save
