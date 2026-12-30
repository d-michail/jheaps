---
# You don't need to edit this file, it's empty on purpose.
# Edit theme's home layout instead if you wanna make some changes
# See: https://jekyllrb.com/docs/themes/#overriding-theme-defaults
layout: page
---

### What is the JHeaps library?

JHeaps is a free library that provides various heap implementations written in Java.

Key features:

* It is easy to use
* The data structures have a well defined interface
* It is fast and well documented
* The heaps are written in a similar way as in the JDK
* It does not depend on other libraries, so classpathing 'jheaps.jar' is sufficient
  to use in your project.
* Supports JDK 8 and above

JHeaps development happens on [github](https://github.com/d-michail/jheaps). Report issues and/or bugs
at the [issue tracker](https://github.com/d-michail/jheaps/issues).


### Available Heaps

The library contains an extensive collection of heap data structures such as:

* Tree-based
  * Fibonacci mergeable and addressable heaps
  * Simple Fibonacci heaps
  * Strict Fibonacci heaps
  * Pairing mergeable and addressable heaps
  * Pure variant of Pairing heaps
  * Costless-meld variant of Pairing heaps
  * Slim heaps (upcoming release)
  * Smooth heaps (upcoming release)
  * Rank-Pairing (type-1) mergeable and addressable heaps
  * Leftist mergeable and addressable heaps
  * Explicit binary tree addressable heaps
  * Binary tree soft heaps
  * Skew heaps
* Dag-based
  * Hollow mergeable and addressable heaps
* Double-ended mergeable and addressable heaps
  * Reflected Fibonacci heaps
  * Reflected Pairing heaps
* Array-based
  * Binary heaps
  * Binary addressable heaps
  * D-ary heaps
  * D-ary addressable heaps
  * Binary weak heaps
  * Binary weak heaps supporting bulk insertion
  * Highly optimized binary heaps for integer keys using the Wegener
   bottom-up heuristic and sentinel values
* Double-ended array-based
  * Binary MinMax heaps
* Monotone heaps
  * Addressable radix heaps with double, long, int or BigInteger keys
  * Non-addressable radix heaps with double, long, int or BigInteger keys

### Latest version & Requirements

The latest version of JHeaps is 0.17.

Every JHeaps release is published to the Maven Central Repository. You can add a dependency from your project as follows:

```
  <groupId>org.jheaps</groupId>
  <artifactId>jheaps</artifactId>
  <version>0.17</version>
```

### Documentation

Extensive documentation of the available classes and interfaces can be found in the latest version's
[javadoc]({{ "/apidocs" | prepend:site.baseurl }}).

### Compatibility

The library requires JDK 8 and above.

### Rust Port

[rheaps](https://github.com/d-michail/rheaps) is an idiomatic Rust port of JHeaps. It provides array, tree,
DAG, double-ended, addressable, meldable, soft and monotone heaps behind a small set of common traits.
Add it to your project with:

```
cargo add rheaps
```

For more information see the following links:

* <https://crates.io/crates/rheaps>
* <https://docs.rs/rheaps>
* <https://github.com/d-michail/rheaps>

### Python Packages

There are two Python packages, neither of which requires a JVM.

The [rheaps](https://pypi.org/project/rheaps/) package is new and provides Python bindings for the Rust port,
built with [PyO3](https://pyo3.rs). Install it with `pip install rheaps`.

* <https://pypi.org/project/rheaps/>
* <https://python-rheaps.readthedocs.io/en/latest/>
* <https://github.com/d-michail/python-rheaps>

The [jheaps](https://pypi.org/project/jheaps/) package provides Python bindings for the Java library itself,
compiled into a self-contained native shared library using [GraalVM](https://www.graalvm.org/). Install it with
`pip install jheaps`.

* <https://pypi.org/project/jheaps/>
* <https://python-jheaps.readthedocs.io/en/latest/>
* <https://github.com/d-michail/python-jheaps/>
* <https://github.com/d-michail/jheaps-capi/>

### Citing JHeaps

If you use JHeaps in your research, please cite the following paper:

D. Michail. [JHeaps: An open-source library of priority queues](https://doi.org/10.1016/j.softx.2021.100869).
SoftwareX, 16:100869, 2021.

```
@article{michail2021jheaps,
  title={JHeaps: An open-source library of priority queues},
  author={Michail, Dimitrios},
  journal={SoftwareX},
  volume={16},
  pages={100869},
  year={2021},
  publisher={Elsevier},
  doi={10.1016/j.softx.2021.100869},
  url={https://doi.org/10.1016/j.softx.2021.100869}
}
```
