require "xcodeproj"
require "fileutils"

project_path = File.join(__dir__, "iosApp.xcodeproj")
FileUtils.rm_rf(project_path)
project = Xcodeproj::Project.new(project_path)
target = project.new_target(:application, "iosApp", :ios, "15.0")

group = project.main_group.new_group("iosApp", "iosApp")
swift = group.new_file("iOSApp.swift")
app_delegate = group.new_file("AppDelegate.swift")
plist = group.new_file("Info.plist")
entitlements = group.new_file("iosApp.entitlements")
assets = group.new_file("Assets.xcassets")
target.source_build_phase.add_file_reference(swift)
target.source_build_phase.add_file_reference(app_delegate)
target.resources_build_phase.add_file_reference(assets)

# GoogleService-Info.plist is developer/Firebase-console-provided, not committed (see
# .gitignore) — matching Android's google-services.json guard in app/build.gradle.kts, only
# bundled as a resource when present so a clean checkout without Firebase configured still
# builds. AppDelegate.swift's own FirebaseApp.configure() guard is what makes push a no-op
# rather than a launch-time crash in that case.
google_service_info_path = File.join(__dir__, "iosApp", "GoogleService-Info.plist")
if File.exist?(google_service_info_path)
  google_service_info = group.new_file("GoogleService-Info.plist")
  target.resources_build_phase.add_file_reference(google_service_info)
end

# Firebase iOS SDK via Swift Package Manager — no Podfile in this project, and SPM package
# references are plain pbxproj metadata that fit the "regenerate iosApp.xcodeproj from scratch
# every run" model this generator already relies on, unlike CocoaPods' separate workspace/Podfile.
# Only FirebaseMessaging is needed; it pulls in FirebaseCore transitively.
firebase_package = project.new(Xcodeproj::Project::Object::XCRemoteSwiftPackageReference)
firebase_package.repositoryURL = "https://github.com/firebase/firebase-ios-sdk"
firebase_package.requirement = { "kind" => "upToNextMajorVersion", "minimumVersion" => "11.0.0" }
project.root_object.package_references << firebase_package

firebase_messaging_product = project.new(Xcodeproj::Project::Object::XCSwiftPackageProductDependency)
firebase_messaging_product.package = firebase_package
firebase_messaging_product.product_name = "FirebaseMessaging"
target.package_product_dependencies << firebase_messaging_product

firebase_build_file = project.new(Xcodeproj::Project::Object::PBXBuildFile)
firebase_build_file.product_ref = firebase_messaging_product
target.frameworks_build_phase.files << firebase_build_file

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
