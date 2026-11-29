import de.kherud.llama.InferenceParameters;
import de.kherud.llama.LlamaModel;
import de.kherud.llama.ModelParameters;

/** CI check: loads the bundled model and asks FamilyFriendly30 a question. */
public class SmokeTest {
    public static void main(String[] args) throws Exception {
        System.out.println("SMOKE: loading " + args[0]);
        System.out.flush();
        long t0 = System.currentTimeMillis();
        LlamaModel model = new LlamaModel(new ModelParameters().setModel(args[0]).setCtxSize(2048).setThreads(4).setGpuLayers(0));
        {
            System.out.println("SMOKE: model loaded in " + (System.currentTimeMillis() - t0) + " ms");
            String[][] asks = {
                {"wholesome", "Steve: hey whats up, can you help me fight these zombies?"},
                {"MENACE (sweet voice, loves explosions, never swears)", "Steve: why did you just blow up that skeleton??"},
            };
            for (String[] ask : asks) {
                String prompt = "<|im_start|>system\nYou are FamilyFriendly30, a super wholesome, family-friendly livestreamer character in Minecraft. "
                        + "You call everyone friend and never swear. Mode: " + ask[0] + ". Reply in one or two short sentences.<|im_end|>\n"
                        + "<|im_start|>user\n" + ask[1] + "<|im_end|>\n<|im_start|>assistant\n";
                System.out.println("SMOKE: generating for " + ask[0]);
                System.out.flush();
                long t1 = System.currentTimeMillis();
                String out = model.complete(new InferenceParameters(prompt).setNPredict(64).setTemperature(0.8f)
                        .setStopStrings("<|im_end|>", "<|im_start|>", "\n"));
                System.out.println("SMOKE [" + ask[0] + "] (" + (System.currentTimeMillis() - t1) + " ms): " + out.trim());
            }
        }
        // Closing the model can hang in this library; the game never closes it, so just exit.
        System.exit(0);
    }
}
