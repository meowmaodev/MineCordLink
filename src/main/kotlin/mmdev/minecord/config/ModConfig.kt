package mmdev.minecord.config

data class ModConfig(
    var token: String = "NOT_SET",
    var gId: String = "NOT_SET",
    var cId: String = "NOT_SET",
    var whitelistRoleId: String = "NOT_SET",
    var botAdminRoleId: String = "NOT_SET"
)
