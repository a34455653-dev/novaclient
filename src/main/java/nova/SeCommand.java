package nova;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;

/** /se hello  -  sends a message to everyone with your group code, on any server. */
public class SeCommand extends CommandBase {
    @Override
    public String getCommandName() {
        return "se";
    }

    @Override
    public java.util.List<String> getCommandAliases() {
        return java.util.Collections.singletonList("moon");
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/se [@friend] <message>";
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("debug")) {
            Rewards.instance.debug();
            return;
        }
        StringBuilder text = new StringBuilder();
        // "/se @Name hi" goes to one friend only
        String to = args.length > 1 && args[0].startsWith("@") ? args[0].substring(1) : "";
        for (int i = to.isEmpty() ? 0 : 1; i < args.length; i++) text.append(args[i]).append(' ');
        Sync.say(to, text.toString());
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return true;
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }
}
