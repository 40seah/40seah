package app.fortyseah.design.text

/** The project's code on GitHub, every app's, which every link to it starts from. */
const val REPOSITORY = "https://github.com/40seah/40seah"

/** Where a person writes to the people who make the apps. */
const val HELP_ADDRESS = "help@40seah.org"

/** [path] in the repository, as `main` has it. */
fun repositoryFile(path: String) = "$REPOSITORY/blob/main/$path"
