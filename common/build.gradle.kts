plugins {
    id("com.possible-triangle.common")
}

common {
    //pinned so it doesnt query neoforged maven for versions
    neoformVersion = "26.2-2"
    accessWidener()
}

dependencies {

    modCompileOnly("curse.maven:sodium-394468:8396429")

}