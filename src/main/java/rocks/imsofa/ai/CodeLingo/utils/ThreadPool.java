package rocks.imsofa.ai.CodeLingo.utils;

import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;

@Component
public class ThreadPool {
    private ThreadPoolExecutor executorService= (ThreadPoolExecutor) Executors.newFixedThreadPool(5);

    public void execute(Runnable runnable){
        executorService.submit(runnable);
    }

    public boolean isBusy(){
        return executorService.getActiveCount() > 0;
    }

    public void shutdown(){
        executorService.shutdownNow();
    }
}
