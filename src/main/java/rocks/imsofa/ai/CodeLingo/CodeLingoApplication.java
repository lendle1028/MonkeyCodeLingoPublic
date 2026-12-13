package rocks.imsofa.ai.CodeLingo;

import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import rocks.imsofa.ai.CodeLingo.entities.Config;

@SpringBootApplication
public class CodeLingoApplication {
	@Autowired
	private Environment env;
	@Autowired
	private Config config;

	public static void main(String[] args) {
		SpringApplication.run(CodeLingoApplication.class, args);
	}

	@EventListener(ApplicationReadyEvent.class)
	public void initialized(){
		//load configuration from environment variables or properties file
		String materialDir=System.getenv("MATERIAL_DIR");
		String openrouterKey=System.getenv("OPENROUTER_KEY");
		String googleClientId=System.getenv("GOOGLE_CLIENT_ID");
		String opencodeGoKey=System.getenv("OPENCODE_GO_KEY");
		String opperKey=System.getenv("OPPER_KEY");
		materialDir=env.getProperty("MATERIAL_DIR", materialDir);
		openrouterKey=env.getProperty("OPENROUTER_KEY", openrouterKey);
		googleClientId=env.getProperty("GOOGLE_CLIENT_ID", googleClientId);
		if(materialDir!=null && !materialDir.isEmpty()){
			config.setMaterialDir(materialDir);
		}
		config.setOpenrouterKey(openrouterKey);
		config.setGoogleClientId(googleClientId);
		config.setOpencodeGoKey(opencodeGoKey);
		config.setOpperKey(opperKey);

		Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
			LogFactory.getLog(CodeLingoApplication.class).error("Uncaught exception in thread " + t.getName(), e);
		});
	}
}
