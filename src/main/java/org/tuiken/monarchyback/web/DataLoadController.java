package org.tuiken.monarchyback.web;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;
import org.tuiken.monarchyback.dal.MonarchNodeRepository;
import org.tuiken.monarchyback.dal.ReignNodeRepository;
import org.tuiken.monarchyback.dal.ThroneNodeRepository;
import org.tuiken.monarchyback.model.load.LoadCsvDto;

@RestController
@RequestMapping("/loadcsv")
@CrossOrigin
@RequiredArgsConstructor
@Profile("local")
public class DataLoadController {

    private final ThroneNodeRepository throneNodeRepository;
    private final MonarchNodeRepository monarchNodeRepository;
    private final ReignNodeRepository reignNodeRepository;

    @GetMapping(path = "/")
    public void loadCsvFull(@RequestBody LoadCsvDto paths) {
        throneNodeRepository.loadThronesCsv(paths.getThronesPath())
                .forEach(t-> System.out.println("Created "+t.getName()));
        monarchNodeRepository.loadMonarchsCsv(paths.getMonarchsPath())
                .forEach(m-> System.out.println("Created " + m.getName()));
        monarchNodeRepository.loadFathersCsv(paths.getFathersPath())
                .forEach(c-> System.out.println("Father set for " + c.getName()));
        monarchNodeRepository.loadMothersCsv(paths.getMothersPath())
                .forEach(c-> System.out.println("Mother set for " + c.getName()));
        reignNodeRepository.loadReignsCsv(paths.getReignsPath())
                .forEach(r-> System.out.println("Reign created for: "+r.getTitle()));
        reignNodeRepository.loadPredecessorsCsv(paths.getReignsPath())
                .forEach(r-> System.out.println("Loaded predecessor for: " + r.getTitle()));
        reignNodeRepository.loadFirstReignsCsv(paths.getFirstsPath())
                .forEach(r-> System.out.println("Reign was set first: "+r.getTitle()));
    }
}
