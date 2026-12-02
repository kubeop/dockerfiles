import hudson.init.InitMilestone
import jenkins.model.Jenkins

def jenkinsHome = System.getenv("JENKINS_HOME")
def markerFile = new File(jenkinsHome, ".cert_init_done")

// 如果标记文件存在，说明已经执行过，直接跳过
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
                
                // 确保目标目录存在
                dst.parentFile.mkdirs()
                
                // Groovy 风格的流复制，自动关闭资源
                src.withInputStream { input ->
                    dst.withOutputStream { output ->
                        output << input
                    }
                }
                
                println "[cert-init] Cert copied successfully."
                
                // 创建标记文件，保证只执行一次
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