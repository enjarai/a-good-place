plugins {
    id("com.possible-triangle.common")
}

common {
    //pinned so it doesnt query neoforged maven for versions
    neoformVersion = "26.3-1"
    accessWidener()
}

dependencies {

    modCompileOnly("curse.maven:sodium-394468:8888038")

}