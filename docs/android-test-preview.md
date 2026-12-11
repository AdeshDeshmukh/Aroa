# Updating Aroa Test on Android

**Aroa Test** uses `com.aroa.app.preview.stable`. It can be installed alongside **Aroa Preview** and regular **Aroa**. Download the **Aroa-Test** artifact from a successful signing run, extract the ZIP on the phone and open `Aroa-Test.apk`. Android should offer **Install** the first time and **Update** for later builds. If an update is rejected, keep the installed copy and check the new APK’s version and signer.

To copy existing test records, open **Settings → Data Sovereignty → Create encrypted backup** in the old app. Save the file outside app storage, then choose **Restore a backup** at Welcome in Aroa Test. Compare a period, symptom and sleep entry on both copies. Reconfigure app lock, pregnancy dates and pill progress where relevant. Both apps have independent storage and notification settings.

## Maintainer setup

1. Create a dedicated PKCS12 keystore with alias `aroa-test` and a long-lived certificate. Use the same strong password for the store and key. Back up the keystore and password privately. For example, the following command prompts for the password in a terminal. Run it in a private directory outside the checkout.

   ```sh
   keytool -genkeypair -storetype PKCS12 -alias aroa-test -keystore aroa-test.p12 \
     -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=Aroa Test'
   keytool -list -v -keystore aroa-test.p12 -alias aroa-test
   ```

2. Configure the GitHub environment `android-preview` to allow deployments from **the main branch only**. Set environment secrets `AROA_TEST_KEYSTORE_BASE64` (base64 of the keystore) and `AROA_TEST_PASSWORD`. Set the environment variable `AROA_TEST_CERT_SHA256` to the public SHA-256 certificate fingerprint from `keytool`, with the colons removed. Keeping these values at environment scope confines the signing key to the protected signing job. Private-repository availability depends on the GitHub plan. [GitHub environment protection](https://docs.github.com/en/actions/reference/workflows-and-actions/deployments-and-environments)
3. Once the workflow is on the default branch, open **Actions → Aroa Test preview → Run workflow**, choose **main**, and enter the full SHA of the reviewed revision with passing project CI. Pull requests run the upgrade check independently. A manual run rebuilds the specified revision, passes the same check and sends that run’s tested APK to an isolated signing job. Only the final **Aroa-Test** artifact is for phone installation.

For the first PR, or on repositories without protected environment secrets, a maintainer can sign on a trusted Linux machine that already has Android Build Tools 35.0.0. Download the **signing-input** artifact from the successful upgrade check on the reviewed revision. Supply the same preview credentials to a trusted copy of the signing script outside the PR checkout and run `bash sign-test-preview.sh candidate.bin Aroa-Test.apk VERSION`, where `VERSION` is twice the workflow run number. This route also uses the long-lived preview key. Keep that key on the signing machine.

The upgrade check installs the first-parent build on a clean Android 14 emulator, seeds a synthetic period day, symptom, sleep duration and protected preference, then replaces it with a higher version and verifies those records. When the parent predates this workflow, it builds the chosen revision twice with different version codes. Both test installations use a disposable key. The signing job uses the long-lived key and verifies the package, version and public certificate before publishing. A rerun of the same workflow run uses the same version code. Choose the newest successful version when updating a phone.
