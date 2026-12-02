import hudson.init.InitMilestone
import jenkins.model.Jenkins

def jenkinsHome = System.getenv("JENKINS_HOME")
def markerFile = new File(jenkinsHome, ".cert_init_done")

if (markerFile.exists()) {
    println "[cert-init] Cert already copied, skipping."
    return
}

Thread.start {
    while (true) {
        def instance = Jenkins.getInstance()
        if (instance == null) {
            Thread.sleep(1500L)
            println "[cert-init] Jenkins instance not ready..."
            continue
        }

        def initLevel = instance.getInitLevel()
        if (initLevel == null) {
            Thread.sleep(1500L)
            println "[cert-init] Jenkins init level not ready..."
            continue
        }

        if (initLevel >= InitMilestone.PLUGINS_STARTED) {
            try {
                def src = new File(System.getenv("REF") + "/update-center-rootCAs/update-center.crt")
                def dst = new File(jenkinsHome + "/war/WEB-INF/update-center-rootCAs/update-center.crt")
                
                dst.parentFile.mkdirs()
                
                src.withInputStream { input ->
                    dst.withOutputStream { output ->
                        output << input
                    }
                }
                
                println "[cert-init] Cert copied successfully."
                
                markerFile.createNewFile()
            } catch (Exception e) {
                System.err.println "[cert-init] Failed to copy cert: ${e.message}"
                e.printStackTrace()
            }
            println "[cert-init] Jenkins init ready..."
            break
        }
        Thread.sleep(1500L)
    }
    println "[cert-init] cert init thread done"
}