
package com.ticketx.catalog;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Component
@Profile("sample-data")
@RequiredArgsConstructor
public class MovieCatalogSeeder implements CommandLineRunner {

    private final MovieRepository movieRepository;

    private record MovieSeed(
            String title,
            String genre,
            String language,
            String rating,
            int duration,
            String releaseDate,
            String description
    ) {}

    @Override
    @Transactional
    public void run(String... args) {
        seedMovies();
    }

    private void seedMovies() {

        List<MovieSeed> movies = List.of(

                // ─────────────── BOLLYWOOD (25) ───────────────

                new MovieSeed("3 Idiots", "Comedy", "Hindi", "U/A", 170, "2009-12-25",
                        "Three engineering students challenge the traditional education system."),

                new MovieSeed("Dangal", "Drama", "Hindi", "U", 161, "2016-12-23",
                        "A former wrestler trains his daughters to become champions."),

                new MovieSeed("PK", "Comedy", "Hindi", "U/A", 153, "2014-12-19",
                        "An alien questions human beliefs and traditions."),

                new MovieSeed("Bajrangi Bhaijaan", "Drama", "Hindi", "U", 163, "2015-07-17",
                        "A kind-hearted man helps a lost Pakistani girl return home."),

                new MovieSeed("Andhadhun", "Thriller", "Hindi", "U/A", 139, "2018-10-05",
                        "A piano player becomes involved in a mysterious crime."),

                new MovieSeed("Drishyam 2", "Thriller", "Hindi", "U/A", 140, "2022-11-18",
                        "A family faces new challenges when an old investigation returns."),

                new MovieSeed("Jawan", "Action", "Hindi", "U/A", 169, "2023-09-07",
                        "A vigilante fights corruption and injustice."),

                new MovieSeed("Pathaan", "Action", "Hindi", "U/A", 146, "2023-01-25",
                        "An Indian agent returns to stop a dangerous global threat."),

                new MovieSeed("Animal", "Action", "Hindi", "A", 201, "2023-12-01",
                        "A complicated father-son relationship leads to violence and revenge."),

                new MovieSeed("Stree 2", "Horror", "Hindi", "U/A", 149, "2024-08-15",
                        "The people of Chanderi face another supernatural threat."),

                new MovieSeed("Chhaava", "Drama", "Hindi", "U/A", 161, "2025-02-14",
                        "A historical drama based on Chhatrapati Sambhaji Maharaj."),

                new MovieSeed("Shershaah", "Drama", "Hindi", "U/A", 135, "2021-08-12",
                        "The inspiring story of Captain Vikram Batra."),

                new MovieSeed("War", "Action", "Hindi", "U/A", 154, "2019-10-02",
                        "An intelligence officer hunts his former mentor."),

                new MovieSeed("Fighter", "Action", "Hindi", "U/A", 166, "2024-01-25",
                        "Indian Air Force pilots face a dangerous mission."),

                new MovieSeed("Zindagi Na Milegi Dobara", "Drama", "Hindi", "U/A", 153, "2011-07-15",
                        "Three friends discover life and friendship during a road trip."),

                new MovieSeed("Queen", "Comedy", "Hindi", "U/A", 146, "2014-03-07",
                        "A young woman independently travels after her wedding is cancelled."),

                new MovieSeed("Barfi!", "Romance", "Hindi", "U", 151, "2012-09-14",
                        "A heartwarming love story about three people."),

                new MovieSeed("Yeh Jawaani Hai Deewani", "Romance", "Hindi", "U/A", 160, "2013-05-31",
                        "Friends reunite and rediscover love and ambition."),

                new MovieSeed("Chennai Express", "Comedy", "Hindi", "U/A", 141, "2013-08-09",
                        "An unexpected journey leads to romance and adventure."),

                new MovieSeed("Bhool Bhulaiyaa 2", "Horror", "Hindi", "U/A", 143, "2022-05-20",
                        "A haunted mansion hides a mysterious supernatural secret."),

                new MovieSeed("Brahmastra", "Fantasy", "Hindi", "U/A", 167, "2022-09-09",
                        "A young man discovers a connection to ancient supernatural powers."),

                new MovieSeed("Kalki 2898 AD", "Sci-Fi", "Hindi", "U/A", 181, "2024-06-27",
                        "A futuristic story inspired by Indian mythology."),

                new MovieSeed("Dunki", "Drama", "Hindi", "U/A", 160, "2023-12-21",
                        "Friends attempt a difficult journey to reach another country."),

                new MovieSeed("Article 15", "Crime", "Hindi", "U/A", 130, "2019-06-28",
                        "A police officer investigates a disturbing crime."),

                new MovieSeed("Kesari", "Action", "Hindi", "U/A", 150, "2019-03-21",
                        "Soldiers defend their position in the historic Battle of Saragarhi."),


                // ─────────────── TOLLYWOOD (20) ───────────────

                new MovieSeed("Baahubali: The Beginning", "Fantasy", "Telugu", "U/A", 159, "2015-07-10",
                        "A young warrior discovers his royal identity."),

                new MovieSeed("Baahubali 2: The Conclusion", "Fantasy", "Telugu", "U/A", 167, "2017-04-28",
                        "The truth behind a kingdom's greatest mystery is revealed."),

                new MovieSeed("RRR", "Action", "Telugu", "U/A", 187, "2022-03-25",
                        "Two revolutionaries form an extraordinary friendship."),

                new MovieSeed("Pushpa: The Rise", "Action", "Telugu", "U/A", 179, "2021-12-17",
                        "A labourer rises through the red sandalwood smuggling world."),

                new MovieSeed("Pushpa 2: The Rule", "Action", "Telugu", "U/A", 200, "2024-12-05",
                        "Pushpa faces new rivals while expanding his influence."),

                new MovieSeed("Arjun Reddy", "Romance", "Telugu", "A", 187, "2017-08-25",
                        "A passionate surgeon struggles after a difficult breakup."),

                new MovieSeed("Geetha Govindam", "Romance", "Telugu", "U", 148, "2018-08-15",
                        "An unexpected misunderstanding changes a young man's love life."),

                new MovieSeed("Ala Vaikunthapurramuloo", "Drama", "Telugu", "U/A", 165, "2020-01-12",
                        "A young man discovers the truth about his family."),

                new MovieSeed("Jersey", "Drama", "Telugu", "U", 157, "2019-04-19",
                        "A former cricketer attempts a comeback for his son."),

                new MovieSeed("Eega", "Fantasy", "Telugu", "U/A", 134, "2012-07-06",
                        "A man returns in an unexpected form to seek justice."),

                new MovieSeed("Magadheera", "Fantasy", "Telugu", "U/A", 147, "2009-07-31",
                        "Two souls reconnect across centuries through destiny."),

                new MovieSeed("Rangasthalam", "Drama", "Telugu", "U/A", 179, "2018-03-30",
                        "A village resident challenges a powerful local leader."),

                new MovieSeed("Major", "Drama", "Telugu", "U/A", 149, "2022-06-03",
                        "The story of Major Sandeep Unnikrishnan."),

                new MovieSeed("Hanu-Man", "Fantasy", "Telugu", "U/A", 158, "2024-01-12",
                        "A young man receives extraordinary powers and faces evil."),

                new MovieSeed("Salaar", "Action", "Telugu", "A", 175, "2023-12-22",
                        "Two friends are caught in a violent power struggle."),

                new MovieSeed("Devara: Part 1", "Action", "Telugu", "U/A", 178, "2024-09-27",
                        "A coastal warrior confronts dangerous forces."),

                new MovieSeed("Dasara", "Action", "Telugu", "A", 159, "2023-03-30",
                        "Friendship and revenge unfold in a mining village."),

                new MovieSeed("Hi Nanna", "Romance", "Telugu", "U/A", 155, "2023-12-07",
                        "A father and daughter experience an emotional journey."),

                new MovieSeed("Sita Ramam", "Romance", "Telugu", "U/A", 163, "2022-08-05",
                        "An old letter reveals a beautiful love story."),

                new MovieSeed("Karthikeya 2", "Mystery", "Telugu", "U/A", 145, "2022-08-13",
                        "An archaeological mystery leads to an ancient secret."),


                // ─────────────── HOLLYWOOD (25) ───────────────

                new MovieSeed("Inception", "Sci-Fi", "English", "U/A", 148, "2010-07-16",
                        "A skilled thief enters dreams to steal and plant ideas."),

                new MovieSeed("Interstellar", "Sci-Fi", "English", "U/A", 169, "2014-11-07",
                        "Astronauts travel beyond Earth in search of humanity's future."),

                new MovieSeed("The Dark Knight", "Action", "English", "U/A", 152, "2008-07-18",
                        "Batman faces the unpredictable Joker."),

                new MovieSeed("Avengers: Endgame", "Action", "English", "U/A", 181, "2019-04-26",
                        "The Avengers attempt to reverse a devastating loss."),

                new MovieSeed("Avengers: Infinity War", "Action", "English", "U/A", 149, "2018-04-27",
                        "The Avengers fight to stop Thanos."),

                new MovieSeed("Spider-Man: No Way Home", "Action", "English", "U/A", 148, "2021-12-17",
                        "Peter Parker faces consequences across multiple universes."),

                new MovieSeed("Doctor Strange", "Fantasy", "English", "U/A", 115, "2016-11-04",
                        "A surgeon discovers the mystical arts."),

                new MovieSeed("Avatar", "Sci-Fi", "English", "U/A", 162, "2009-12-18",
                        "A human joins an alien civilisation on Pandora."),

                new MovieSeed("Avatar: The Way of Water", "Sci-Fi", "English", "U/A", 192, "2022-12-16",
                        "The Sully family explores the oceans of Pandora."),

                new MovieSeed("Titanic", "Romance", "English", "U/A", 195, "1997-12-19",
                        "A tragic voyage brings two young people together."),

                new MovieSeed("The Notebook", "Romance", "English", "U/A", 123, "2004-06-25",
                        "A lasting love story unfolds across decades."),

                new MovieSeed("The Conjuring", "Horror", "English", "A", 112, "2013-07-19",
                        "Paranormal investigators explore a terrifying farmhouse."),

                new MovieSeed("The Nun", "Horror", "English", "A", 96, "2018-09-07",
                        "A mysterious abbey hides a terrifying presence."),

                new MovieSeed("A Quiet Place", "Horror", "English", "U/A", 90, "2018-04-06",
                        "A family must remain silent to survive."),

                new MovieSeed("Joker", "Thriller", "English", "A", 122, "2019-10-04",
                        "A troubled comedian descends into chaos."),

                new MovieSeed("Shutter Island", "Mystery", "English", "A", 138, "2010-02-19",
                        "A detective investigates a disappearance at an isolated hospital."),

                new MovieSeed("The Shawshank Redemption", "Drama", "English", "A", 142, "1994-09-23",
                        "Two prisoners form an enduring friendship."),

                new MovieSeed("Forrest Gump", "Drama", "English", "U/A", 142, "1994-07-06",
                        "An ordinary man experiences extraordinary moments in history."),

                new MovieSeed("The Lion King", "Animation", "English", "U", 88, "1994-06-24",
                        "A young lion learns to accept his destiny."),

                new MovieSeed("Finding Nemo", "Animation", "English", "U", 100, "2003-05-30",
                        "A father searches the ocean for his missing son."),

                new MovieSeed("Toy Story", "Animation", "English", "U", 81, "1995-11-22",
                        "Toys come to life when humans are not around."),

                new MovieSeed("Coco", "Animation", "English", "U", 105, "2017-11-22",
                        "A young musician discovers his family's musical history."),

                new MovieSeed("The Matrix", "Sci-Fi", "English", "A", 136, "1999-03-31",
                        "A hacker discovers the truth about his reality."),

                new MovieSeed("Jurassic Park", "Adventure", "English", "U/A", 127, "1993-06-11",
                        "A dinosaur theme park becomes a fight for survival."),

                new MovieSeed("Gladiator", "Action", "English", "A", 155, "2000-05-05",
                        "A betrayed Roman general seeks justice and revenge.")
        );

        int added = 0;
        int skipped = 0;

        for (MovieSeed seed : movies) {

            if (movieRepository.findByTitleIgnoreCase(seed.title()).isPresent()) {
                skipped++;
                continue;
            }

            Movie movie = Movie.builder()
                    .title(seed.title())
                    .genre(seed.genre())
                    .language(seed.language())
                    .rating(seed.rating())
                    .durationMinutes(seed.duration())
                    .releaseDate(LocalDate.parse(seed.releaseDate()))
                    .description(seed.description())
                    .posterUrl(null)
                    .avgScore(0.0)
                    .build();

            movieRepository.save(movie);
            added++;
        }

        System.out.println("======================================");
        System.out.println("       TICKETX MOVIE CATALOGUE");
        System.out.println("======================================");
        System.out.println("Movies added: " + added);
        System.out.println("Movies already present: " + skipped);
        System.out.println("Total entries checked: " + movies.size());
        System.out.println("No shows or seats were created.");
        System.out.println("======================================");
    }
}
